package it.shoppingrao.archivio.controller;

import it.shoppingrao.archivio.config.AppContextListener;
import it.shoppingrao.archivio.model.Prodotto;
import it.shoppingrao.archivio.service.NotFoundException;
import it.shoppingrao.archivio.service.ProdottoService;
import it.shoppingrao.archivio.service.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller MVC dedicato alla modifica dei prodotti (Sezione 3 della specifica).
 * - doGet: recupera il Model Prodotto tramite Service/DAO e fa forward alla View JSP.
 * - doPost: valida i dati inviati dal form, aggiorna il Model sul DB e applica PRG.
 */
@WebServlet("/admin/prodotti/modifica")
public class ModificaProdottoServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(ModificaProdottoServlet.class.getName());
    private ProdottoService prodottoService;

    @Override
    public void init() throws ServletException {
        this.prodottoService = AppContextListener.getProdottoService(getServletContext());
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!AdminRequestHelper.isSessioneAutenticata(req)) {
            resp.sendRedirect(req.getContextPath() + "/admin/login");
            return;
        }

        String idRaw = req.getParameter("id");
        try {
            long id = Long.parseLong(idRaw != null ? idRaw.trim() : "");
            // MVC: il Controller carica il Model (Prodotto), lo passa in request e fa forward alla View JSP
            Prodotto prodotto = prodottoService.getProdottoById(id);
            req.setAttribute("prodotto", prodotto);
            req.getRequestDispatcher("/WEB-INF/views/admin/modifica-prodotto.jsp").forward(req, resp);
        } catch (NumberFormatException | ValidationException e) {
            resp.sendRedirect(req.getContextPath() + "/admin/prodotti?err=invalid_id");
        } catch (NotFoundException e) {
            resp.sendRedirect(req.getContextPath() + "/admin/prodotti?err=not_found");
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Errore DB nel caricamento prodotto per modifica ID=" + idRaw, e);
            req.setAttribute("errore", AdminRequestHelper.messaggioErroreDatabase(e));
            req.getRequestDispatcher("/WEB-INF/views/admin/modifica-prodotto.jsp").forward(req, resp);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!AdminRequestHelper.isSessioneAutenticata(req)) {
            resp.sendRedirect(req.getContextPath() + "/admin/login");
            return;
        }
        req.setCharacterEncoding("UTF-8");

        String idRaw = req.getParameter("id");
        Long id;
        try {
            id = Long.parseLong(idRaw != null ? idRaw.trim() : "");
        } catch (NumberFormatException e) {
            resp.sendRedirect(req.getContextPath() + "/admin/prodotti?err=invalid_id");
            return;
        }

        Prodotto modello = new Prodotto();
        modello.setId(id);
        try {
            modello = AdminRequestHelper.parseProdottoDaForm(req);
            modello.setId(id);
            prodottoService.aggiornaProdotto(modello);
            // Pattern Post-Redirect-Get (PRG): evita la doppia sottomissione del form se l'utente aggiorna la pagina
            resp.sendRedirect(req.getContextPath() + "/admin/prodotti?msg=updated");
        } catch (ValidationException e) {
            AdminRequestHelper.ripopolaProdottoDaRequest(modello, req);
            req.setAttribute("errore", e.getMessage());
            req.setAttribute("prodotto", modello);
            req.getRequestDispatcher("/WEB-INF/views/admin/modifica-prodotto.jsp").forward(req, resp);
        } catch (NotFoundException e) {
            resp.sendRedirect(req.getContextPath() + "/admin/prodotti?err=not_found");
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Errore DB durante aggiornamento prodotto ID=" + id, e);
            AdminRequestHelper.ripopolaProdottoDaRequest(modello, req);
            req.setAttribute("errore", AdminRequestHelper.messaggioErroreDatabase(e));
            req.setAttribute("prodotto", modello);
            req.getRequestDispatcher("/WEB-INF/views/admin/modifica-prodotto.jsp").forward(req, resp);
        }
    }
}
