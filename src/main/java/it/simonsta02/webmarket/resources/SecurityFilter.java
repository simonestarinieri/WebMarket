package it.simonsta02.webmarket.resources;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * Common front-end filter:
 * <ul>
 *   <li>forces the UTF-8 character encoding of the request parameters;</li>
 *   <li>rejects every POST that does not carry a valid CSRF token;</li>
 *   <li>adds a few defensive HTTP headers.</li>
 * </ul>
 *
 * @author sims
 */
public class SecurityFilter implements Filter {

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse,
            FilterChain chain) throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;

        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");

        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "SAMEORIGIN");
        response.setHeader("Referrer-Policy", "same-origin");
        response.setHeader("Content-Security-Policy",
                "default-src 'self'; img-src 'self' data:; style-src 'self'; "
                + "script-src 'self'; form-action 'self'; base-uri 'none'; frame-ancestors 'self'");

        if ("POST".equalsIgnoreCase(request.getMethod()) && !FormToken.isValid(request)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("text/html;charset=UTF-8");
            try (PrintWriter out = response.getWriter()) {
                out.print("<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"utf-8\">"
                        + "<title>Invalid form</title></head><body>"
                        + "<h1>Invalid or expired form</h1>"
                        + "<p>The form could not be verified (missing or expired security token). "
                        + "Please reload the page and try again.</p>"
                        + "<p><a href=\"" + HtmlUtil.escape(request.getContextPath()) + "/Login\">Go to the login page</a></p>"
                        + "</body></html>");
            }
            return;
        }

        chain.doFilter(request, response);
    }
}
