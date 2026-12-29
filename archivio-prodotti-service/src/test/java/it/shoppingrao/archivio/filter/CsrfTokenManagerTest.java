package it.shoppingrao.archivio.filter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsrfTokenManagerTest {

    private static HttpSession fakeSession(Map<String, Object> attrs) {
        return (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getAttribute" -> attrs.get((String) args[0]);
                    case "setAttribute" -> {
                        attrs.put((String) args[0], args[1]);
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );
    }

    private static HttpServletRequest fakeRequest(String csrfParam) {
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getParameter" -> CsrfTokenManager.PARAM_NAME.equals(args[0]) ? csrfParam : null;
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );
    }

    @Test
    void ensureERotateToken_gestisconoCorrettamenteIlCicloDiVita() {
        Map<String, Object> attrs = new HashMap<>();
        HttpSession session = fakeSession(attrs);

        String t1 = CsrfTokenManager.ensureToken(session);
        String t2 = CsrfTokenManager.ensureToken(session);
        assertEquals(t1, t2);

        String t3 = CsrfTokenManager.rotateToken(session);
        assertNotEquals(t1, t3);
    }

    @Test
    void isValid_accettaSoloTokenCorrispondente() {
        Map<String, Object> attrs = new HashMap<>();
        HttpSession session = fakeSession(attrs);
        String token = CsrfTokenManager.ensureToken(session);

        assertTrue(CsrfTokenManager.isValid(fakeRequest(token), session));
        assertFalse(CsrfTokenManager.isValid(fakeRequest("errato"), session));
        assertFalse(CsrfTokenManager.isValid(fakeRequest(null), session));
        assertFalse(CsrfTokenManager.isValid(fakeRequest(token), null));
    }
}
