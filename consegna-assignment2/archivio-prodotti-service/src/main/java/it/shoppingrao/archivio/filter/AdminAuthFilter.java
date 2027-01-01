package it.shoppingrao.archivio.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Protegge tutte le rotte /admin/* verificando il flag loggedIn in sessione.
 */
@WebFilter("/admin/*")
public class AdminAuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        // La pagina di login deve restare accessibile anche a chi non è ancora autenticato
        String path = request.getServletPath();
        if ("/admin/login".equals(path)) {
            chain.doFilter(req, res);
            return;
        }

        // getSession(false) evita di creare una nuova sessione vuota per gli utenti non autenticati
        HttpSession session = request.getSession(false);
        boolean isLoggedIn = session != null && Boolean.TRUE.equals(session.getAttribute("loggedIn"));
        if (!isLoggedIn) {
            response.sendRedirect(request.getContextPath() + "/admin/login");
            return;
        }

        // Utente autenticato: garantisce presenza del token CSRF in sessione
        CsrfTokenManager.ensureToken(session);

        // Per tutte le richieste POST protette (creazione, modifica, eliminazione) valida il token CSRF
        if ("POST".equalsIgnoreCase(request.getMethod()) && !CsrfTokenManager.isValid(request, session)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Token di sicurezza CSRF mancante o non valido.");
            return;
        }

        // Utente autenticato e richiesta valida: prosegue verso la Servlet/JSP richiesta
        chain.doFilter(req, res);
    }
}
