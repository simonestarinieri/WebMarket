package it.simonsta02.webmarket.resources;

import it.simonsta02.webmarket.resources.entity.Notifications;
import it.simonsta02.webmarket.resources.entity.Users;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.util.Date;
import java.util.List;

/**
 * Creates and reads the in-application notifications shown in the
 * dashboards. All the methods must be called inside an active transaction,
 * except for the read-only queries.
 *
 * @author sims
 */
public final class NotificationService {

    private NotificationService() {
    }

    public static void notifyUser(EntityManager em, Integer userId, Integer requestId,
            String type, String message) {
        if (userId == null) {
            return;
        }
        em.persist(new Notifications(userId, requestId, type, message, new Date()));
    }

    public static void notifyTechnicians(EntityManager em, Integer requestId,
            String type, String message) {
        for (Users technician : technicians(em)) {
            notifyUser(em, technician.getUserId(), requestId, type, message);
        }
    }

    public static List<Users> technicians(EntityManager em) {
        TypedQuery<Users> query = em.createNamedQuery("Users.findByRole", Users.class);
        query.setParameter("role", Users.ROLE_TECHNICIAN);
        return query.getResultList();
    }

    public static List<Notifications> recent(EntityManager em, Integer userId, int max) {
        TypedQuery<Notifications> query = em.createNamedQuery("Notifications.findRecent", Notifications.class);
        query.setParameter("userId", userId);
        query.setMaxResults(max);
        return query.getResultList();
    }

    public static long unread(EntityManager em, Integer userId) {
        TypedQuery<Long> query = em.createNamedQuery("Notifications.countUnread", Long.class);
        query.setParameter("userId", userId);
        return query.getSingleResult();
    }

    public static void markAllRead(EntityManager em, Integer userId) {
        em.createNamedQuery("Notifications.markAllRead")
                .setParameter("userId", userId)
                .setParameter("now", new Date())
                .executeUpdate();
    }
}
