package it.simonsta02.webmarket.resources.view;

import it.simonsta02.webmarket.resources.EMF;
import it.simonsta02.webmarket.resources.Mails;
import it.simonsta02.webmarket.resources.NotificationService;
import it.simonsta02.webmarket.resources.Statuses;
import it.simonsta02.webmarket.resources.entity.Attributes;
import it.simonsta02.webmarket.resources.entity.Categories;
import it.simonsta02.webmarket.resources.entity.Notifications;
import it.simonsta02.webmarket.resources.entity.RequestAttributes;
import it.simonsta02.webmarket.resources.entity.Requests;
import it.simonsta02.webmarket.resources.entity.Users;
import it.simonsta02.webmarket.resources.view.model.CategoryNode;
import it.simonsta02.webmarket.resources.view.model.CategoryTree;
import it.simonsta02.webmarket.resources.view.model.RequestView;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * Purchaser dashboard: the list of the requests of the logged in purchaser
 * and the form used to create a new purchase request.
 *
 * @author sims
 */
public class Customer extends BaseServlet {

    private static final int MAX_NOTE = 2000;

    @Override
    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Users purchaser = requireRole(request, response, Users.ROLE_PURCHASER);
        if (purchaser == null) {
            return;
        }
        if ("POST".equalsIgnoreCase(request.getMethod())) {
            switch (textOrEmpty(request, "action")) {
                case "createRequest" -> createRequest(request, purchaser);
                case "markNotificationsRead" -> markNotificationsRead(purchaser);
                default -> {
                }
            }
            if (request.getAttribute("formError") == null) {
                redirect(request, response, "/Customer");
                return;
            }
        }
        Map<String, Object> model = model(request);
        consumeFlash(request, model);
        Object formError = request.getAttribute("formError");
        if (formError != null) {
            model.put("error", formError);
            model.put("noteValue", request.getAttribute("noteValue"));
            model.put("categoryValue", request.getAttribute("categoryValue"));
        }
        fillModel(model, purchaser);
        render(request, response, model, "Customer");
    }

    private void fillModel(Map<String, Object> model, Users purchaser) {
        EntityManager em = EMF.create();
        try {
            List<Categories> categories = em.createNamedQuery("Categories.findAll", Categories.class).getResultList();
            List<Attributes> attributes = em.createNamedQuery("Attributes.findAll", Attributes.class).getResultList();
            List<CategoryNode> tree = CategoryTree.build(categories, attributes);
            List<CategoryNode> selectable = new ArrayList<>();
            collectSelectable(tree, selectable);

            TypedQuery<Requests> query = em.createNamedQuery("Requests.findByCreator", Requests.class);
            query.setParameter("createdBy", purchaser.getUserId());
            List<Requests> requests = query.getResultList();

            List<RequestView> active = new ArrayList<>();
            List<RequestView> closed = new ArrayList<>();
            for (Requests request : requests) {
                RequestView view = RequestView.of(em, request, categories);
                if (view.isClosed()) {
                    closed.add(view);
                } else {
                    if (Statuses.AWAITING_DECISION.equals(request.getStatus())) {
                        view.setHighlight(true);
                        view.setHighlightReason("A proposal is waiting for your decision");
                    }
                    active.add(view);
                }
            }
            model.put("categoryTree", tree);
            model.put("categoryOptions", selectable);
            model.put("activeRequests", active);
            model.put("closedRequests", closed);
            model.put("notifications", NotificationService.recent(em, purchaser.getUserId(), NOTIFICATIONS_PREVIEW));
            model.put("unreadNotifications", NotificationService.unread(em, purchaser.getUserId()));
        } catch (RuntimeException ex) {
            log(ex);
            model.put("error", "The dashboard could not be loaded. Please try again.");
        } finally {
            em.close();
        }
    }

    private void collectSelectable(List<CategoryNode> nodes, List<CategoryNode> out) {
        for (CategoryNode node : nodes) {
            if (node.isSelectable()) {
                out.add(node);
            }
            collectSelectable(node.getChildren(), out);
        }
    }

    private void createRequest(HttpServletRequest request, Users purchaser) {
        Integer categoryId = integer(request, "category");
        String note = text(request, "note");
        request.setAttribute("categoryValue", categoryId);
        request.setAttribute("noteValue", note);
        if (categoryId == null) {
            request.setAttribute("formError", "Please select a product category.");
            return;
        }
        if (note != null && note.length() > MAX_NOTE) {
            request.setAttribute("formError", "The note is too long (maximum " + MAX_NOTE + " characters).");
            return;
        }
        EntityManager em = EMF.create();
        try {
            em.getTransaction().begin();
            Categories category = em.find(Categories.class, categoryId);
            if (category == null) {
                em.getTransaction().rollback();
                request.setAttribute("formError", "The selected category does not exist.");
                return;
            }
            Long children = em.createQuery(
                    "SELECT COUNT(c) FROM Categories c WHERE c.superCategory = :id", Long.class)
                    .setParameter("id", categoryId).getSingleResult();
            if (children > 0) {
                em.getTransaction().rollback();
                request.setAttribute("formError", "Please select a leaf category.");
                return;
            }

            Date now = new Date();
            Requests purchaseRequest = new Requests(purchaser.getUserId(), categoryId, note, now);
            em.persist(purchaseRequest);
            em.flush();

            TypedQuery<Attributes> attributes = em.createNamedQuery("Attributes.findByCategory", Attributes.class);
            attributes.setParameter("categoryId", categoryId);
            for (Attributes attribute : attributes.getResultList()) {
                boolean indifferent = request.getParameter("ind_" + attribute.getAttributeId()) != null;
                String value = indifferent ? null : text(request, "attr_" + attribute.getAttributeId());
                if (value != null && value.length() > 255) {
                    em.getTransaction().rollback();
                    request.setAttribute("formError", "The value of \"" + attribute.getName()
                            + "\" is too long (maximum 255 characters).");
                    return;
                }
                em.persist(new RequestAttributes(purchaseRequest.getRequestId(),
                        attribute.getAttributeId(), value));
            }

            NotificationService.notifyTechnicians(em, purchaseRequest.getRequestId(),
                    Notifications.TYPE_REQUEST_CREATED,
                    "New purchase request #" + purchaseRequest.getRequestId()
                    + " (" + category.getTitle() + ") submitted by " + purchaser.getEmail());
            List<Users> technicians = NotificationService.technicians(em);
            em.getTransaction().commit();

            Mails.send(purchaser, "Request #" + purchaseRequest.getRequestId() + " created",
                    "Your purchase request has been created",
                    "Request #" + purchaseRequest.getRequestId() + " for the category \""
                    + category.getTitle() + "\" has been submitted to the technical staff. "
                    + "You will be notified when a proposal is available.",
                    purchaseRequest.getRequestId());
            Mails.sendAll(technicians, "New request #" + purchaseRequest.getRequestId(),
                    "A new purchase request is waiting for a technician",
                    "Request #" + purchaseRequest.getRequestId() + " (" + category.getTitle()
                    + ") has been submitted by " + purchaser.getEmail() + ".",
                    purchaseRequest.getRequestId());
            flash(request, "Your purchase request #" + purchaseRequest.getRequestId()
                    + " has been created.");
        } catch (RuntimeException ex) {
            log(ex);
            request.setAttribute("formError", "The request could not be created. Please try again.");
        } finally {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            em.close();
        }
    }

    private void markNotificationsRead(Users purchaser) {
        EntityManager em = EMF.create();
        try {
            em.getTransaction().begin();
            NotificationService.markAllRead(em, purchaser.getUserId());
            em.getTransaction().commit();
        } catch (RuntimeException ex) {
            log(ex);
        } finally {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            em.close();
        }
    }
}
