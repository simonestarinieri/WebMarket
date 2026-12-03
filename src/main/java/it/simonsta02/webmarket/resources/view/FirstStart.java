package it.simonsta02.webmarket.resources.view;

import it.simonsta02.webmarket.resources.EMF;
import it.simonsta02.webmarket.resources.Encrypter;
import it.simonsta02.webmarket.resources.entity.Users;
import jakarta.persistence.EntityManager;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

/**
 * One-time bootstrap: the administrator account created by the SQL script
 * has the placeholder hash '!bootstrap' and must be given a real password
 * before anybody can log in. The state is stored in the database, so a
 * redeployment cannot reset it (unlike a static flag).
 *
 * @author sims
 */
public class FirstStart extends BaseServlet {

    @Override
    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        EntityManager em = EMF.create();
        try {
            Users admin = findBootstrapAdmin(em);
            if (admin == null) {
                redirect(request, response, "/Login");
                return;
            }
            Map<String, Object> model = model(request);
            if ("POST".equalsIgnoreCase(request.getMethod())) {
                if (changePassword(request, model, admin)) {
                    redirect(request, response, "/Login");
                    return;
                }
            }
            model.put("adminEmail", admin.getEmail());
            render(request, response, model, "FirstStart");
        } finally {
            em.close();
        }
    }

    private Users findBootstrapAdmin(EntityManager em) {
        try {
            return em.createQuery(
                    "SELECT u FROM Users u WHERE u.passwordHash = '!bootstrap'", Users.class)
                    .setMaxResults(1)
                    .getResultStream()
                    .findFirst()
                    .orElse(null);
        } catch (RuntimeException ex) {
            log(ex);
            return null;
        }
    }

    private boolean changePassword(HttpServletRequest request, Map<String, Object> model, Users admin) {
        String password = request.getParameter("pwd");
        String confirm = request.getParameter("pwd2");
        if (password == null || password.length() < 8
                || !password.matches(".*[a-z].*") || !password.matches(".*[A-Z].*")
                || !password.matches(".*[0-9].*")) {
            model.put("error", "The password must be at least 8 characters long and contain "
                    + "a lowercase letter, an uppercase letter and a digit.");
            return false;
        }
        if (!password.equals(confirm)) {
            model.put("error", "The two passwords do not match.");
            return false;
        }
        EntityManager em = EMF.create();
        try {
            em.getTransaction().begin();
            Users managed = em.find(Users.class, admin.getUserId());
            managed.setPasswordHash(Encrypter.getInstance().hashPassword(password));
            em.getTransaction().commit();
            return true;
        } catch (RuntimeException ex) {
            log(ex);
            model.put("error", "The password could not be updated. Please try again.");
            return false;
        } finally {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            em.close();
        }
    }
}
