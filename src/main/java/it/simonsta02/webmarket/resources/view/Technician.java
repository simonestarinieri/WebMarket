package it.simonsta02.webmarket.resources.view;

import it.simonsta02.webmarket.resources.EMF;
import it.simonsta02.webmarket.resources.Mails;
import it.simonsta02.webmarket.resources.NotificationService;
import it.simonsta02.webmarket.resources.Statuses;
import it.simonsta02.webmarket.resources.entity.Attributes;
import it.simonsta02.webmarket.resources.entity.Categories;
import it.simonsta02.webmarket.resources.entity.Notifications;
import it.simonsta02.webmarket.resources.entity.Requests;
import it.simonsta02.webmarket.resources.entity.Users;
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
 * Technician dashboard: unassigned requests and the requests managed by the
 * logged in technician.
 *
 * @author sims
 */
public class Technician extends BaseServlet {

    @Override
    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Users technician = requireRole(request, response, Users.ROLE_TECHNICIAN);
        if (technician == null) {
            return;
        }
        if ("POST".equalsIgnoreCase(request.getMethod())) {
            switch (textOrEmpty(request, "action")) {
                case "claim" -> claim(request, technician);
                case "markNotificationsRead" -> markNotificationsRead(technician);
                default -> {
                }
            }
            if (request.getAttribute("formError") == null) {
                redirect(request, response, "/Technician");
                return;
            }
        }
        Map<String, Object> model = model(request);
        consumeFlash(request, model);
        Object formError = request.getAttribute("formError");
        if (formError != null) {
            model.put("error", formError);
        }
        fillModel(model, technician);
        render(request, response, model, "Technician");
    }

    private void fillModel(Map<String, Object> model, Users technician) {
        EntityManager em = EMF.create();
        try {
            List<Categories> categories = em.createNamedQuery("Categories.findAll", Categories.class).getResultList();
            List<Attributes> attributes = em.createNamedQuery("Attributes.findAll", Attributes.class).getResultList();

            TypedQuery<Requests> unassigned = em.createNamedQuery("Requests.findUnassigned", Requests.class);
            List<RequestView> pending = new ArrayList<>();
            for (Requests request : unassigned.getResultList()) {
                pending.add(RequestView.of(em, request, categories));
            }

            TypedQuery<Requests> mine = em.createNamedQuery("Requests.findByManager", Requests.class);
            mine.setParameter("managedBy", technician.getUserId());
            List<RequestView> active = new ArrayList<>();
            List<RequestView> closed = new ArrayList<>();
            for (Requests request : mine.getResultList()) {
                RequestView view = RequestView.of(em, request, categories);
                if (view.isClosed()) {
                    closed.add(view);
                    continue;
                }
                switch (request.getStatus()) {
                    case Statuses.APPROVED -> {
                        view.setHighlight(true);
                        view.setHighlightReason("Proposal accepted: define the purchase order");
                    }
                    case Statuses.AWAITING_DECISION -> view.setHighlightReason(
                            "Waiting for the purchaser's decision");
                    case Statuses.ASSIGNED -> {
                        if (view.isProposalRejected()) {
                            view.setHighlight(true);
                            view.setHighlightReason("Proposal rejected: submit a new proposal");
                        }
                    }
                    default -> {
                    }
                }
                active.add(view);
            }
            model.put("pendingRequests", pending);
            model.put("activeRequests", active);
            model.put("closedRequests", closed);
            model.put("notifications", NotificationService.recent(em, technician.getUserId(), NOTIFICATIONS_PREVIEW));
            model.put("unreadNotifications", NotificationService.unread(em, technician.getUserId()));
            model.put("technicianCount", em.createQuery(
                    "SELECT COUNT(u) FROM Users u WHERE u.role = 'technician'", Long.class).getSingleResult());
        } catch (RuntimeException ex) {
            log(ex);
            model.put("error", "The dashboard could not be loaded. Please try again.");
        } finally {
            em.close();
        }
    }

    /**
     * Takes charge of a request. The update is conditional on the request
     * still being unassigned, so two technicians can never claim it.
     */
    private void claim(HttpServletRequest request, Users technician) {
        Integer requestId = integer(request, "requestId");
        if (requestId == null) {
            request.setAttribute("formError", "The request identifier is missing.");
            return;
        }
        EntityManager em = EMF.create();
        try {
            em.getTransaction().begin();
            int updated = em.createQuery("UPDATE Requests r SET r.managedBy = :me, "
                    + "r.status = 'assigned', r.updateTime = :now, r.version = r.version + 1 "
                    + "WHERE r.requestId = :id AND r.managedBy IS NULL AND r.status = 'pending'")
                    .setParameter("me", technician.getUserId())
                    .setParameter("now", new Date())
                    .setParameter("id", requestId)
                    .executeUpdate();
            if (updated == 0) {
                em.getTransaction().rollback();
                request.setAttribute("formError", "This request has already been taken by another technician.");
                return;
            }
            Requests managed = em.find(Requests.class, requestId);
            Users creator = em.find(Users.class, managed.getCreatedBy());
            NotificationService.notifyUser(em, managed.getCreatedBy(), requestId,
                    Notifications.TYPE_REQUEST_ASSIGNED,
                    "Technician " + technician.getEmail() + " is now in charge of request #"
                    + requestId);
            em.getTransaction().commit();

            Mails.send(creator, "Request #" + requestId + " assigned",
                    "A technician is now handling your request",
                    "Technician " + technician.getEmail() + " is now in charge of request #"
                    + requestId + ". You will be notified as soon as a proposal is available.",
                    requestId);
            flash(request, "You are now in charge of request #" + requestId + ".");
        } catch (RuntimeException ex) {
            log(ex);
            request.setAttribute("formError", "The request could not be assigned. Please try again.");
        } finally {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            em.close();
        }
    }

    private void markNotificationsRead(Users technician) {
        EntityManager em = EMF.create();
        try {
            em.getTransaction().begin();
            NotificationService.markAllRead(em, technician.getUserId());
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
