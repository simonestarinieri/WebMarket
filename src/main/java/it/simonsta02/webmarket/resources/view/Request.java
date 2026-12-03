package it.simonsta02.webmarket.resources.view;

import it.simonsta02.webmarket.resources.EMF;
import it.simonsta02.webmarket.resources.Mails;
import it.simonsta02.webmarket.resources.NotificationService;
import it.simonsta02.webmarket.resources.Statuses;
import it.simonsta02.webmarket.resources.entity.Attributes;
import it.simonsta02.webmarket.resources.entity.Categories;
import it.simonsta02.webmarket.resources.entity.Notifications;
import it.simonsta02.webmarket.resources.entity.Proposals;
import it.simonsta02.webmarket.resources.entity.RequestAttributes;
import it.simonsta02.webmarket.resources.entity.Requests;
import it.simonsta02.webmarket.resources.entity.Users;
import it.simonsta02.webmarket.resources.view.model.AttributeView;
import it.simonsta02.webmarket.resources.view.model.CategoryTree;
import it.simonsta02.webmarket.resources.view.model.RequestView;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * Detail page of one purchase request and all the workflow actions
 * (claim, propose, accept, reject, order, close).
 *
 * @author sims
 */
public class Request extends BaseServlet {

    private static final int MAX_TEXT = 4000;

    @Override
    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Users user = requireUser(request, response);
        if (user == null) {
            return;
        }
        Integer requestId = integer(request, "id");
        if (requestId == null) {
            redirect(request, response, dashboardOf(user));
            return;
        }
        EntityManager em = EMF.create();
        try {
            Requests purchaseRequest = em.find(Requests.class, requestId);
            if (purchaseRequest == null) {
                plainError(response, HttpServletResponse.SC_NOT_FOUND,
                        "The requested purchase request does not exist.");
                return;
            }
            if (!canView(purchaseRequest, user)) {
                plainError(response, HttpServletResponse.SC_FORBIDDEN,
                        "This purchase request does not belong to you.");
                return;
            }
            Map<String, Object> model = model(request);
            consumeFlash(request, model);
            if ("POST".equalsIgnoreCase(request.getMethod())) {
                String error = perform(em, request, user, purchaseRequest);
                if (error == null) {
                    redirect(request, response, "/Request?id=" + requestId);
                    return;
                }
                model.put("error", error);
            }
            buildModel(em, model, purchaseRequest, user);
            render(request, response, model, "Request");
        } catch (RuntimeException ex) {
            log(ex);
            if (!response.isCommitted()) {
                plainError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                        "The page could not be loaded. Please try again.");
            }
        } finally {
            em.close();
        }
    }

    private boolean canView(Requests purchaseRequest, Users user) {
        if (user.isAdministrator()) {
            return true;
        }
        if (user.isPurchaser()) {
            return user.getUserId().equals(purchaseRequest.getCreatedBy());
        }
        if (user.isTechnician()) {
            return purchaseRequest.getManagedBy() == null
                    || user.getUserId().equals(purchaseRequest.getManagedBy());
        }
        return false;
    }

    private String perform(EntityManager em, HttpServletRequest request, Users user,
            Requests purchaseRequest) {
        String action = textOrEmpty(request, "action");
        return switch (action) {
            case "claim" -> claim(em, request, user, purchaseRequest);
            case "propose" -> propose(em, request, user, purchaseRequest);
            case "accept" -> accept(em, request, user, purchaseRequest);
            case "reject" -> reject(em, request, user, purchaseRequest);
            case "order" -> markOrdered(em, request, user, purchaseRequest);
            case "close" -> close(em, request, user, purchaseRequest);
            default -> "Unknown action.";
        };
    }

    // ------------------------------------------------------------------
    // actions
    // ------------------------------------------------------------------
    private String claim(EntityManager em, HttpServletRequest request, Users user, Requests purchaseRequest) {
        if (!user.isTechnician()) {
            return "Only technicians can take charge of a request.";
        }
        if (purchaseRequest.getManagedBy() != null) {
            return "This request already has a technician in charge.";
        }
        try {
            em.getTransaction().begin();
            int updated = em.createQuery("UPDATE Requests r SET r.managedBy = :me, "
                    + "r.status = 'assigned', r.updateTime = :now, r.version = r.version + 1 "
                    + "WHERE r.requestId = :id AND r.managedBy IS NULL AND r.status = 'pending'")
                    .setParameter("me", user.getUserId())
                    .setParameter("now", new Date())
                    .setParameter("id", purchaseRequest.getRequestId())
                    .executeUpdate();
            if (updated == 0) {
                em.getTransaction().rollback();
                return "This request has already been taken by another technician.";
            }
            Users creator = em.find(Users.class, purchaseRequest.getCreatedBy());
            NotificationService.notifyUser(em, purchaseRequest.getCreatedBy(),
                    purchaseRequest.getRequestId(), Notifications.TYPE_REQUEST_ASSIGNED,
                    "Technician " + user.getEmail() + " is now in charge of request #"
                    + purchaseRequest.getRequestId());
            em.getTransaction().commit();
            Mails.send(creator, "Request #" + purchaseRequest.getRequestId() + " assigned",
                    "A technician is now handling your request",
                    "Technician " + user.getEmail() + " is now in charge of request #"
                    + purchaseRequest.getRequestId() + ".",
                    purchaseRequest.getRequestId());
            flash(request, "You are now in charge of request #" + purchaseRequest.getRequestId() + ".");
            return null;
        } catch (RuntimeException ex) {
            log(ex);
            return "The request could not be assigned. Please try again.";
        } finally {
            rollbackIfActive(em);
        }
    }

    private String propose(EntityManager em, HttpServletRequest request, Users user,
            Requests purchaseRequest) {
        if (!user.isTechnician() || !user.getUserId().equals(purchaseRequest.getManagedBy())) {
            return "Only the technician in charge can insert a proposal.";
        }
        if (!Statuses.ASSIGNED.equals(purchaseRequest.getStatus())) {
            return "A proposal can only be inserted on a request that is assigned and has no pending proposal.";
        }
        String producer = text(request, "producer");
        String productName = text(request, "productName");
        String productCode = text(request, "productCode");
        String link = text(request, "link");
        String priceText = text(request, "price");
        String description = text(request, "description");
        String notes = text(request, "notes");

        if (producer == null || productName == null || productCode == null || link == null
                || priceText == null) {
            return "Manufacturer, product name, product code, price and link are required.";
        }
        if (producer.length() > 255 || productName.length() > 255 || productCode.length() > 255) {
            return "Manufacturer, product name and product code must be shorter than 255 characters.";
        }
        if (!isValidHttpUrl(link) || link.length() > 512) {
            return "The link must be an absolute http:// or https:// URL.";
        }
        if ((description != null && description.length() > MAX_TEXT)
                || (notes != null && notes.length() > MAX_TEXT)) {
            return "Description and notes must be shorter than " + MAX_TEXT + " characters.";
        }
        BigDecimal price;
        try {
            price = new BigDecimal(priceText.replace(',', '.')).setScale(2, java.math.RoundingMode.HALF_UP);
        } catch (NumberFormatException ex) {
            return "The price is not a valid number.";
        }
        if (price.signum() < 0 || price.compareTo(new BigDecimal("99999999.99")) > 0) {
            return "The price is out of the allowed range.";
        }

        try {
            em.getTransaction().begin();
            long revision = em.createNamedQuery("Proposals.countByRequest", Long.class)
                    .setParameter("requestId", purchaseRequest.getRequestId())
                    .getSingleResult() + 1;
            Proposals proposal = new Proposals();
            proposal.setRequestId(purchaseRequest.getRequestId());
            proposal.setRevision((int) revision);
            proposal.setProducer(producer);
            proposal.setProductName(productName);
            proposal.setProductCode(productCode);
            proposal.setPrice(price);
            proposal.setUrl(link);
            proposal.setDescription(description);
            proposal.setNotes(notes);
            proposal.setCreatedBy(user.getUserId());
            proposal.setCreationTime(new Date());
            proposal.setStatus(Proposals.STATUS_SUBMITTED);
            em.persist(proposal);

            Requests managed = em.find(Requests.class, purchaseRequest.getRequestId());
            managed.setStatus(Statuses.AWAITING_DECISION);
            managed.setUpdateTime(new Date());

            Users creator = em.find(Users.class, managed.getCreatedBy());
            String message = "A proposal is available for request #" + managed.getRequestId()
                    + " (revision " + revision + "): " + productName + " by " + producer
                    + " - " + price + " EUR.";
            NotificationService.notifyUser(em, managed.getCreatedBy(), managed.getRequestId(),
                    Notifications.TYPE_PROPOSAL_SUBMITTED, message);
            em.getTransaction().commit();

            Mails.send(creator, "Proposal for request #" + managed.getRequestId(),
                    "A proposal is waiting for your decision", message,
                    managed.getRequestId());
            flash(request, "The proposal has been submitted to the purchaser.");
            return null;
        } catch (RuntimeException ex) {
            log(ex);
            return "The proposal could not be saved. Please try again.";
        } finally {
            rollbackIfActive(em);
        }
    }

    private String accept(EntityManager em, HttpServletRequest request, Users user,
            Requests purchaseRequest) {
        if (!user.isPurchaser() || !user.getUserId().equals(purchaseRequest.getCreatedBy())) {
            return "Only the purchaser who created the request can decide about the proposal.";
        }
        if (!Statuses.AWAITING_DECISION.equals(purchaseRequest.getStatus())) {
            return "There is no proposal waiting for a decision.";
        }
        try {
            em.getTransaction().begin();
            Proposals current = currentProposal(em, purchaseRequest.getRequestId());
            if (current == null || !current.isSubmitted()) {
                em.getTransaction().rollback();
                return "There is no proposal waiting for a decision.";
            }
            current.setStatus(Proposals.STATUS_ACCEPTED);
            current.setDecisionTime(new Date());
            Requests managed = em.find(Requests.class, purchaseRequest.getRequestId());
            managed.setStatus(Statuses.APPROVED);
            managed.setUpdateTime(new Date());
            Users manager = managed.getManagedBy() == null ? null
                    : em.find(Users.class, managed.getManagedBy());
            NotificationService.notifyUser(em, managed.getManagedBy(), managed.getRequestId(),
                    Notifications.TYPE_PROPOSAL_ACCEPTED,
                    "The purchaser accepted the proposal for request #" + managed.getRequestId()
                    + ": please define the purchase order.");
            em.getTransaction().commit();

            Mails.send(manager, "Proposal accepted for request #" + managed.getRequestId(),
                    "The proposal has been accepted",
                    "The purchaser accepted the proposal for request #" + managed.getRequestId()
                    + ". Please define the purchase order and mark the request as ordered.",
                    managed.getRequestId());
            flash(request, "The proposal has been accepted.");
            return null;
        } catch (RuntimeException ex) {
            log(ex);
            return "The proposal could not be accepted. Please try again.";
        } finally {
            rollbackIfActive(em);
        }
    }

    private String reject(EntityManager em, HttpServletRequest request, Users user,
            Requests purchaseRequest) {
        if (!user.isPurchaser() || !user.getUserId().equals(purchaseRequest.getCreatedBy())) {
            return "Only the purchaser who created the request can decide about the proposal.";
        }
        if (!Statuses.AWAITING_DECISION.equals(purchaseRequest.getStatus())) {
            return "There is no proposal waiting for a decision.";
        }
        String reason = text(request, "reason");
        if (reason == null) {
            return "Please explain why you reject the proposal.";
        }
        if (reason.length() > MAX_TEXT) {
            return "The motivation is too long (maximum " + MAX_TEXT + " characters).";
        }
        try {
            em.getTransaction().begin();
            Proposals current = currentProposal(em, purchaseRequest.getRequestId());
            if (current == null || !current.isSubmitted()) {
                em.getTransaction().rollback();
                return "There is no proposal waiting for a decision.";
            }
            current.setStatus(Proposals.STATUS_REJECTED);
            current.setRejectionReason(reason);
            current.setDecisionTime(new Date());
            Requests managed = em.find(Requests.class, purchaseRequest.getRequestId());
            managed.setStatus(Statuses.ASSIGNED);
            managed.setUpdateTime(new Date());
            Users manager = managed.getManagedBy() == null ? null
                    : em.find(Users.class, managed.getManagedBy());
            NotificationService.notifyUser(em, managed.getManagedBy(), managed.getRequestId(),
                    Notifications.TYPE_PROPOSAL_REJECTED,
                    "The purchaser rejected the proposal for request #" + managed.getRequestId()
                    + ". Motivation: " + reason);
            em.getTransaction().commit();

            Mails.send(manager, "Proposal rejected for request #" + managed.getRequestId(),
                    "The proposal has been rejected",
                    "The purchaser rejected the proposal for request #" + managed.getRequestId()
                    + ". Motivation: " + reason + ". Please submit a new proposal.",
                    managed.getRequestId());
            flash(request, "The proposal has been rejected and the technician has been notified.");
            return null;
        } catch (RuntimeException ex) {
            log(ex);
            return "The proposal could not be rejected. Please try again.";
        } finally {
            rollbackIfActive(em);
        }
    }

    private String markOrdered(EntityManager em, HttpServletRequest request, Users user,
            Requests purchaseRequest) {
        if (!user.isTechnician() || !user.getUserId().equals(purchaseRequest.getManagedBy())) {
            return "Only the technician in charge can mark the request as ordered.";
        }
        if (!Statuses.APPROVED.equals(purchaseRequest.getStatus())) {
            return "Only a request with an approved proposal can be marked as ordered.";
        }
        try {
            em.getTransaction().begin();
            Requests managed = em.find(Requests.class, purchaseRequest.getRequestId());
            Date now = new Date();
            managed.setStatus(Statuses.ORDERED);
            managed.setOrderTime(now);
            managed.setUpdateTime(now);
            Users creator = em.find(Users.class, managed.getCreatedBy());
            NotificationService.notifyUser(em, managed.getCreatedBy(), managed.getRequestId(),
                    Notifications.TYPE_ORDERED,
                    "The order for request #" + managed.getRequestId()
                    + " has been placed. You can close the request when the product is delivered.");
            em.getTransaction().commit();

            Mails.send(creator, "Request #" + managed.getRequestId() + " ordered",
                    "Your order has been placed",
                    "The order for request #" + managed.getRequestId()
                    + " has been placed. When the product is delivered, open the request and "
                    + "close it, reporting whether the product is accepted, not compliant or not working.",
                    managed.getRequestId());
            flash(request, "The request has been marked as ordered.");
            return null;
        } catch (RuntimeException ex) {
            log(ex);
            return "The request could not be updated. Please try again.";
        } finally {
            rollbackIfActive(em);
        }
    }

    private String close(EntityManager em, HttpServletRequest request, Users user,
            Requests purchaseRequest) {
        if (!user.isPurchaser() || !user.getUserId().equals(purchaseRequest.getCreatedBy())) {
            return "Only the purchaser who created the request can close it.";
        }
        if (!Statuses.ORDERED.equals(purchaseRequest.getStatus())) {
            return "Only an ordered request can be closed.";
        }
        String outcome = textOrEmpty(request, "outcome");
        if (!Statuses.isValidOutcome(outcome)) {
            return "Please select the outcome of the delivery.";
        }
        String outcomeNote = text(request, "outcomeNote");
        if (outcomeNote != null && outcomeNote.length() > MAX_TEXT) {
            return "The note is too long (maximum " + MAX_TEXT + " characters).";
        }
        try {
            em.getTransaction().begin();
            Requests managed = em.find(Requests.class, purchaseRequest.getRequestId());
            Date now = new Date();
            managed.setStatus(Statuses.CLOSED);
            managed.setOutcome(outcome);
            managed.setOutcomeNote(outcomeNote);
            managed.setClosureTime(now);
            managed.setUpdateTime(now);
            Users manager = managed.getManagedBy() == null ? null
                    : em.find(Users.class, managed.getManagedBy());
            NotificationService.notifyUser(em, managed.getManagedBy(), managed.getRequestId(),
                    Notifications.TYPE_CLOSED,
                    "Request #" + managed.getRequestId() + " has been closed: "
                    + Statuses.outcomeLabel(outcome));
            em.getTransaction().commit();

            Mails.send(manager, "Request #" + managed.getRequestId() + " closed",
                    "The request has been closed",
                    "Request #" + managed.getRequestId() + " has been closed: "
                    + Statuses.outcomeLabel(outcome)
                    + (outcomeNote == null ? "." : ". Note: " + outcomeNote),
                    managed.getRequestId());
            flash(request, "The request has been closed.");
            return null;
        } catch (RuntimeException ex) {
            log(ex);
            return "The request could not be closed. Please try again.";
        } finally {
            rollbackIfActive(em);
        }
    }

    // ------------------------------------------------------------------
    // view
    // ------------------------------------------------------------------
    private void buildModel(EntityManager em, Map<String, Object> model, Requests purchaseRequest,
            Users user) {
        List<Categories> categories = em.createNamedQuery("Categories.findAll", Categories.class).getResultList();
        Users creator = em.find(Users.class, purchaseRequest.getCreatedBy());
        Users manager = purchaseRequest.getManagedBy() == null ? null
                : em.find(Users.class, purchaseRequest.getManagedBy());

        List<AttributeView> attributes = new ArrayList<>();
        TypedQuery<RequestAttributes> values = em.createNamedQuery("RequestAttributes.findByRequest", RequestAttributes.class);
        values.setParameter("requestId", purchaseRequest.getRequestId());
        for (RequestAttributes value : values.getResultList()) {
            Attributes attribute = em.find(Attributes.class, value.getAttributeId());
            if (attribute != null) {
                attributes.add(new AttributeView(attribute.getName(), value.getValue()));
            }
        }

        TypedQuery<Proposals> proposalsQuery = em.createNamedQuery("Proposals.findByRequest", Proposals.class);
        proposalsQuery.setParameter("requestId", purchaseRequest.getRequestId());
        List<Proposals> proposals = proposalsQuery.getResultList();
        Proposals current = proposals.isEmpty() ? null : proposals.get(0);

        boolean creator_ = user.getUserId().equals(purchaseRequest.getCreatedBy());
        boolean manager_ = user.getUserId().equals(purchaseRequest.getManagedBy());
        String status = purchaseRequest.getStatus();

        model.put("request", purchaseRequest);
        model.put("view", RequestView.of(em, purchaseRequest, categories));
        model.put("creator", creator);
        model.put("manager", manager);
        model.put("categoryPath", CategoryTree.path(categories, purchaseRequest.getCategoryId()));
        model.put("attributes", attributes);
        model.put("proposals", proposals);
        model.put("currentProposal", current);
        model.put("statusLabel", Statuses.label(status));
        model.put("outcomeLabel", Statuses.outcomeLabel(purchaseRequest.getOutcome()));
        model.put("canClaim", user.isTechnician() && purchaseRequest.getManagedBy() == null
                && Statuses.PENDING.equals(status));
        model.put("canPropose", user.isTechnician() && manager_
                && Statuses.ASSIGNED.equals(status));
        model.put("canDecide", user.isPurchaser() && creator_
                && Statuses.AWAITING_DECISION.equals(status)
                && current != null && current.isSubmitted());
        model.put("canOrder", user.isTechnician() && manager_
                && Statuses.APPROVED.equals(status));
        model.put("canClose", user.isPurchaser() && creator_
                && Statuses.ORDERED.equals(status));
        model.put("isCreator", creator_);
        model.put("isManager", manager_);
    }

    private Proposals currentProposal(EntityManager em, Integer requestId) {
        TypedQuery<Proposals> query = em.createNamedQuery("Proposals.findByRequest", Proposals.class);
        query.setParameter("requestId", requestId);
        query.setMaxResults(1);
        List<Proposals> proposals = query.getResultList();
        return proposals.isEmpty() ? null : proposals.get(0);
    }

    private static void rollbackIfActive(EntityManager em) {
        if (em.getTransaction().isActive()) {
            em.getTransaction().rollback();
        }
    }
}
