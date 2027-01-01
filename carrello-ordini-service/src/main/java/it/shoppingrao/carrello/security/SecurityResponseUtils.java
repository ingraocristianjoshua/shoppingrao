package it.shoppingrao.carrello.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Helper per scrivere risposte 401/403 coerenti con il formato atteso dal client
 * (XML per carrello/ordini, JSON per le altre API REST).
 */
public final class SecurityResponseUtils {

    private SecurityResponseUtils() {
    }

    public static void writeUnauthorized(HttpServletRequest request, HttpServletResponse response, String message)
            throws IOException {
        writeError(request, response, HttpServletResponse.SC_UNAUTHORIZED, "UNAUTHORIZED", message);
    }

    public static void writeForbidden(HttpServletRequest request, HttpServletResponse response, String message)
            throws IOException {
        writeError(request, response, HttpServletResponse.SC_FORBIDDEN, "FORBIDDEN", message);
    }

    /**
     * Risposta per un account disabilitato o cancellato mentre la sessione era aperta:
     * 401 per le API, redirect al login con messaggio per le pagine HTML.
     */
    public static void writeAccountNonAttivo(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        if (request.getRequestURI().startsWith("/api/")) {
            writeUnauthorized(request, response,
                    "Account disabilitato o non più attivo. Effettua nuovamente il login.");
        } else {
            response.sendRedirect("/login.html?error=disabled");
        }
    }

    public static void writeForbiddenHtml(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("text/html;charset=UTF-8");
        response.getWriter().write("""
                <!DOCTYPE html>
                <html lang="it">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <title>shoppingrao.it - Accesso Negato</title>
                  <link rel="stylesheet" href="/css/style.css?v=9.8">
                </head>
                <body>
                  <main class="container">
                    <section class="confirm-card" aria-label="Accesso negato">
                      <h2 class="auth-title">Accesso negato (403)</h2>
                      <p class="auth-subtitle">Non disponi dei permessi necessari per accedere a questa area riservata.</p>
                      <div class="confirm-actions">
                        <a href="/index.html" class="btn btn-primary">Torna al catalogo</a>
                      </div>
                    </section>
                  </main>
                </body>
                </html>
                """);
    }

    private static void writeError(HttpServletRequest request,
                                   HttpServletResponse response,
                                   int status,
                                   String code,
                                   String message) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        String uri = request.getRequestURI();
        if (uri.startsWith("/api/carrello") || uri.startsWith("/api/ordini")) {
            response.setContentType(MediaType.APPLICATION_XML_VALUE);
            String xml = "<errore><codice>" + escapeXml(code) + "</codice><messaggio>"
                    + escapeXml(message) + "</messaggio></errore>";
            response.getWriter().write(xml);
        } else {
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            String json = "{\"codice\":\"" + escapeJson(code) + "\",\"messaggio\":\"" + escapeJson(message) + "\"}";
            response.getWriter().write(json);
        }
    }

    private static String escapeXml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
