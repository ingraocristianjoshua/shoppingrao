package it.shoppingrao.archivio.filter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Gestione token CSRF per i form POST dell'area amministrazione.
 * Usa solo API standard JDK (SecureRandom, Base64, MessageDigest.isEqual).
 */
public final class CsrfTokenManager {

    public static final String SESSION_ATTR = "csrfToken";
    public static final String PARAM_NAME = "csrfToken";
    private static final SecureRandom RANDOM = new SecureRandom();

    private CsrfTokenManager() {
    }

    /**
     * Restituisce il token CSRF presente in sessione, generandone uno nuovo se assente.
     */
    public static String ensureToken(HttpSession session) {
        Object existing = session.getAttribute(SESSION_ATTR);
        if (existing instanceof String token && !token.isBlank()) {
            return token;
        }
        return rotateToken(session);
    }

    /**
     * Genera e memorizza un nuovo token CSRF casuale (es. dopo login).
     */
    public static String rotateToken(HttpSession session) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        session.setAttribute(SESSION_ATTR, token);
        return token;
    }

    /**
     * Confronta in tempo costante il token inviato nel form con quello salvato in sessione.
     */
    public static boolean isValid(HttpServletRequest req, HttpSession session) {
        if (session == null) {
            return false;
        }
        Object expectedObj = session.getAttribute(SESSION_ATTR);
        String provided = req.getParameter(PARAM_NAME);
        if (!(expectedObj instanceof String expected) || provided == null || provided.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                provided.getBytes(StandardCharsets.UTF_8)
        );
    }
}
