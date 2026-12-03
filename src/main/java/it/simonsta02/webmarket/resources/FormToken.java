package it.simonsta02.webmarket.resources;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Per-session anti-CSRF token. Every form of the application carries the
 * token as a hidden field and {@link SecurityFilter} verifies it on POST.
 *
 * @author sims
 */
public final class FormToken {

    public static final String PARAMETER = "csrfToken";
    public static final String SESSION_ATTRIBUTE = "csrfToken";

    private static final SecureRandom RANDOM = new SecureRandom();

    private FormToken() {
    }

    public static String ensure(HttpSession session) {
        Object existing = session.getAttribute(SESSION_ATTRIBUTE);
        if (existing instanceof String token && !token.isBlank()) {
            return token;
        }
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        session.setAttribute(SESSION_ATTRIBUTE, token);
        return token;
    }

    public static boolean isValid(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }
        Object expected = session.getAttribute(SESSION_ATTRIBUTE);
        String actual = request.getParameter(PARAMETER);
        if (!(expected instanceof String expectedToken) || actual == null || actual.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(expectedToken.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                actual.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
}
