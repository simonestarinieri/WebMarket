package it.simonsta02.webmarket.resources.view;

import it.simonsta02.webmarket.resources.EMF;
import it.simonsta02.webmarket.resources.Encrypter;
import it.simonsta02.webmarket.resources.entity.Users;
import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.TypedQuery;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Map;

/**
 * Login page and authentication.
 *
 * @author sims
 */
public class Login extends BaseServlet {

    @Override
    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (bootstrapRequired()) {
            redirect(request, response, "/FirstStart");
            return;
        }
        Users user = currentUser(request);
        if (user != null) {
            redirect(request, response, dashboardOf(user));
            return;
        }
        Map<String, Object> model = model(request);
        if ("POST".equalsIgnoreCase(request.getMethod())) {
            if (authenticate(request, response, model)) {
                return;
            }
        }
        render(request, response, model, "Login");
    }

    private boolean authenticate(HttpServletRequest request, HttpServletResponse response,
            Map<String, Object> model) throws IOException {
        String email = text(request, "email");
        String password = request.getParameter("pwd");
        if (email == null || password == null || password.isEmpty()) {
            model.put("error", "Please enter both your e-mail address and your password.");
            return false;
        }
        EntityManager em = EMF.create();
        try {
            TypedQuery<Users> query = em.createNamedQuery("Users.findByEmail", Users.class);
            query.setParameter("email", email.toLowerCase());
            Users user;
            try {
                user = query.getSingleResult();
            } catch (NoResultException ex) {
                model.put("error", "E-mail address or password not valid.");
                return false;
            }
            Encrypter encrypter = Encrypter.getInstance();
            if (!encrypter.verifyPassword(password, user.getPasswordHash())) {
                model.put("error", "E-mail address or password not valid.");
                return false;
            }
            if (encrypter.needsUpgrade(user.getPasswordHash())) {
                em.getTransaction().begin();
                Users managed = em.find(Users.class, user.getUserId());
                managed.setPasswordHash(encrypter.hashPassword(password));
                em.getTransaction().commit();
                user.setPasswordHash(managed.getPasswordHash());
            }
            HttpSession session = request.getSession(true);
            request.changeSessionId();
            session.setAttribute("usr", user);
            redirect(request, response, dashboardOf(user));
            return true;
        } catch (RuntimeException ex) {
            log(ex);
            model.put("error", "The login service is temporarily unavailable.");
            return false;
        } finally {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            em.close();
        }
    }

    private boolean bootstrapRequired() {
        EntityManager em = EMF.create();
        try {
            Long pending = em.createQuery(
                    "SELECT COUNT(u) FROM Users u WHERE u.passwordHash = '!bootstrap'", Long.class)
                    .getSingleResult();
            return pending > 0;
        } catch (RuntimeException ex) {
            log(ex);
            return false;
        } finally {
            em.close();
        }
    }
}
