package it.simonsta02.webmarket.resources.view;

import it.simonsta02.webmarket.resources.FormToken;
import it.simonsta02.webmarket.resources.entity.Users;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Helpers shared by all the view servlets: session handling, role checks,
 * rendering and parameter parsing.
 *
 * @author sims
 */
public abstract class BaseServlet extends HttpServlet {

    protected static final int NOTIFICATIONS_PREVIEW = 8;

    protected static void log(Throwable error) {
        Logger.getLogger(BaseServlet.class.getName()).log(Level.SEVERE, null, error);
    }

    protected Users currentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object user = session.getAttribute("usr");
        return user instanceof Users users ? users : null;
    }

    /**
     * @return the logged in user, or null after having redirected the client
     *         to the login page.
     */
    protected Users requireUser(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        Users user = currentUser(request);
        if (user == null) {
            redirect(request, response, "/Login");
            return null;
        }
        return user;
    }

    /**
     * @return the logged in user if it has the expected role, or null after
     *         having redirected the client to its own dashboard.
     */
    protected Users requireRole(HttpServletRequest request, HttpServletResponse response,
            String role) throws IOException {
        Users user = requireUser(request, response);
        if (user == null) {
            return null;
        }
        if (!role.equals(user.getRole())) {
            redirect(request, response, dashboardOf(user));
            return null;
        }
        return user;
    }

    public static String dashboardOf(Users user) {
        if (user == null) {
            return "/Login";
        }
        return switch (user.getRole()) {
            case Users.ROLE_ADMIN -> "/Admin";
            case Users.ROLE_TECHNICIAN -> "/Technician";
            default -> "/Customer";
        };
    }

    protected Map<String, Object> model(HttpServletRequest request) {
        Map<String, Object> model = new HashMap<>();
        model.put("ctx", request.getContextPath());
        Users user = currentUser(request);
        if (user != null) {
            model.put("user", user);
            model.put("dashboard", dashboardOf(user));
        }
        model.put(FormToken.PARAMETER, FormToken.ensure(request.getSession(true)));
        return model;
    }

    /**
     * Stores a message that will be displayed once on the next rendered page
     * (post/redirect/get pattern).
     */
    protected void flash(HttpServletRequest request, String message) {
        request.getSession(true).setAttribute("flash", message);
    }

    protected void consumeFlash(HttpServletRequest request, Map<String, Object> model) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return;
        }
        Object message = session.getAttribute("flash");
        if (message != null) {
            model.put("result", message);
            session.removeAttribute("flash");
        }
    }

    protected void render(HttpServletRequest request, HttpServletResponse response,
            Map<String, Object> model, String template) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        try {
            String html = TemplateManager.getInstance().render(template, model);
            response.getWriter().write(html);
        } catch (Exception ex) {
            log(ex);
            if (!response.isCommitted()) {
                response.reset();
                plainError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                        "The page could not be generated. Please try again later.");
            }
        }
    }

    protected void redirect(HttpServletRequest request, HttpServletResponse response, String path)
            throws IOException {
        response.sendRedirect(request.getContextPath() + path);
    }

    protected void plainError(HttpServletResponse response, int status, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType("text/html;charset=UTF-8");
        try (PrintWriter out = response.getWriter()) {
            out.print("<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"utf-8\">"
                    + "<title>WebMarket</title></head><body><h1>WebMarket</h1><p>"
                    + it.simonsta02.webmarket.resources.HtmlUtil.escape(message)
                    + "</p><p><a href=\"Login\">Go to the login page</a></p></body></html>");
        }
    }

    protected Integer integer(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * @return the trimmed parameter, or null when absent/blank.
     */
    protected String text(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        if (value == null) {
            return null;
        }
        value = value.trim();
        return value.isEmpty() ? null : value;
    }

    protected String textOrEmpty(HttpServletRequest request, String name) {
        String value = text(request, name);
        return value == null ? "" : value;
    }

    /**
     * Validates a link entered by a technician: only absolute http/https URLs
     * are accepted, so that javascript: or data: URLs can never be rendered.
     */
    protected static boolean isValidHttpUrl(String value) {
        if (value == null) {
            return false;
        }
        try {
            java.net.URI uri = new java.net.URI(value);
            String scheme = uri.getScheme();
            return uri.isAbsolute() && uri.getHost() != null
                    && ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme));
        } catch (java.net.URISyntaxException ex) {
            return false;
        }
    }

    @Override
    public String getServletInfo() {
        return "WebMarket view servlet";
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }

    protected abstract void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException;
}
