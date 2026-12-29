package it.shoppingrao.archivio.controller;

import it.shoppingrao.archivio.config.AppConfig;
import it.shoppingrao.archivio.filter.CsrfTokenManager;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Controller di autenticazione amministratore.
 * Legge le credenziali dal file di configurazione esterno e gestisce il flag 'loggedIn' in HttpSession.
 */
@WebServlet("/admin/login")
public class LoginServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session != null && Boolean.TRUE.equals(session.getAttribute("loggedIn"))) {
            resp.sendRedirect(req.getContextPath() + "/admin/prodotti");
            return;
        }
        req.getRequestDispatcher("/WEB-INF/views/admin/login.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String username = req.getParameter("username");
        String password = req.getParameter("password");

        // Credenziali lette da config.properties (nessun segreto hard-coded nel codice Java)
        String expectedUser = AppConfig.getAdminUsername();
        String expectedPass = AppConfig.getAdminPassword();

        if (username != null && password != null
                && expectedUser.equals(username.trim())
                && expectedPass.equals(password)) {
            // Crea/recupera la HttpSession e ruota l'ID di sessione contro session fixation
            HttpSession session = req.getSession(true);
            req.changeSessionId();
            session.setAttribute("loggedIn", Boolean.TRUE);
            session.setAttribute("adminUsername", expectedUser);
            CsrfTokenManager.rotateToken(session);
            // Redirect (PRG) verso la dashboard admin per evitare il reinvio del form al refresh
            resp.sendRedirect(req.getContextPath() + "/admin/prodotti");
            return;
        }

        // Forward verso la JSP mantenendo lo status 401 e il messaggio di errore nella request
        resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        req.setAttribute("errore", "Credenziali non valide. Verifica username e password.");
        req.setAttribute("usernameInserito", username != null ? username.trim() : "");
        req.getRequestDispatcher("/WEB-INF/views/admin/login.jsp").forward(req, resp);
    }
}
