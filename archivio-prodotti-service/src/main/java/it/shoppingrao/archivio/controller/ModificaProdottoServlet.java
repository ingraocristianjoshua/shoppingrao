package it.shoppingrao.archivio.controller;

import it.shoppingrao.archivio.config.AppContextListener;
import it.shoppingrao.archivio.model.Prodotto;
import it.shoppingrao.archivio.service.ConflictException;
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
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller MVC dedicato alla modifica dei prodotti (Sezione 3 della specifica).
 * - doGet: recupera il Model Prodotto tramite Service/DAO e fa forward alla View JSP.
 * - doPost: valida i dati inviati dal form, aggiorna con optimistic locking e applica PRG.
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
        String categoriaFiltro = req.getParameter("categoria");
        try {
            long id = Long.parseLong(idRaw != null ? idRaw.trim() : "");
            Prodotto prodotto = prodottoService.getProdottoById(id);
            req.setAttribute("prodotto", prodotto);
            req.setAttribute("categoriaFiltro", categoriaFiltro);
            req.getRequestDispatcher("/WEB-INF/views/admin/modifica-prodotto.jsp").forward(req, resp);
        } catch (NumberFormatException | ValidationException e) {
            resp.sendRedirect(AdminRequestHelper.buildListaRedirect(
                    req.getContextPath(), "err", "invalid_id", categoriaFiltro));
        } catch (NotFoundException e) {
            resp.sendRedirect(AdminRequestHelper.buildListaRedirect(
                    req.getContextPath(), "err", "not_found", categoriaFiltro));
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

        String categoriaFiltro = req.getParameter("categoriaFiltro");
        String idRaw = req.getParameter("id");
        Long id;
        try {
            id = Long.parseLong(idRaw != null ? idRaw.trim() : "");
        } catch (NumberFormatException e) {
            resp.sendRedirect(AdminRequestHelper.buildListaRedirect(
                    req.getContextPath(), "err", "invalid_id", categoriaFiltro));
            return;
        }

        LocalDateTime expectedUpdatedAt = parseVersione(req.getParameter("dataAggiornamento"));
        Prodotto modello = new Prodotto();
        modello.setId(id);
        modello.setDataAggiornamento(expectedUpdatedAt);

        try {
            modello = AdminRequestHelper.parseProdottoDaForm(req);
            modello.setId(id);
            modello.setDataAggiornamento(expectedUpdatedAt);
            prodottoService.aggiornaProdotto(modello, expectedUpdatedAt);
            resp.sendRedirect(AdminRequestHelper.buildListaRedirect(
                    req.getContextPath(), "msg", "updated", categoriaFiltro));
        } catch (ConflictException e) {
            AdminRequestHelper.ripopolaProdottoDaRequest(modello, req);
            modello.setDataAggiornamento(expectedUpdatedAt);
            resp.setStatus(HttpServletResponse.SC_CONFLICT);
            req.setAttribute("errore", e.getMessage());
            req.setAttribute("prodotto", modello);
            req.setAttribute("categoriaFiltro", categoriaFiltro);
            req.getRequestDispatcher("/WEB-INF/views/admin/modifica-prodotto.jsp").forward(req, resp);
        } catch (ValidationException e) {
            AdminRequestHelper.ripopolaProdottoDaRequest(modello, req);
            modello.setDataAggiornamento(expectedUpdatedAt);
            req.setAttribute("errore", e.getMessage());
            req.setAttribute("prodotto", modello);
            req.setAttribute("categoriaFiltro", categoriaFiltro);
            req.getRequestDispatcher("/WEB-INF/views/admin/modifica-prodotto.jsp").forward(req, resp);
        } catch (NotFoundException e) {
            resp.sendRedirect(AdminRequestHelper.buildListaRedirect(
                    req.getContextPath(), "err", "not_found", categoriaFiltro));
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Errore DB durante aggiornamento prodotto ID=" + id, e);
            AdminRequestHelper.ripopolaProdottoDaRequest(modello, req);
            modello.setDataAggiornamento(expectedUpdatedAt);
            req.setAttribute("errore", AdminRequestHelper.messaggioErroreDatabase(e));
            req.setAttribute("prodotto", modello);
            req.setAttribute("categoriaFiltro", categoriaFiltro);
            req.getRequestDispatcher("/WEB-INF/views/admin/modifica-prodotto.jsp").forward(req, resp);
        }
    }

    // Converte il timestamp nascosto nel form usato per l'optimistic locking su data_aggiornamento
    private LocalDateTime parseVersione(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(raw.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
