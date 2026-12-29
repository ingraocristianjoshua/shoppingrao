package it.shoppingrao.archivio.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Invalida la sessione dell'amministratore al logout.
 */
@WebServlet("/admin/logout")
public class LogoutServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        eseguiLogout(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        eseguiLogout(req, resp);
    }

    private void eseguiLogout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        // getSession(false): recupera la sessione solo se esiste già, poi la invalida
        // distruggendo tutti gli attributi memorizzati (incluso 'loggedIn')
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        resp.sendRedirect(req.getContextPath() + "/admin/login?logout=1");
    }
}
