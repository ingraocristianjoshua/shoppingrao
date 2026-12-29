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
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller amministrazione per elencare, inserire ed eliminare prodotti.
 */
@WebServlet(urlPatterns = {"/admin/prodotti", "/admin/prodotti/nuovo", "/admin/prodotti/elimina", "/admin/prodotti/toggle"})
public class AdminProdottiServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(AdminProdottiServlet.class.getName());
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

        String servletPath = req.getServletPath();
        if ("/admin/prodotti/nuovo".equals(servletPath)) {
            Prodotto vuoto = new Prodotto();
            vuoto.setAttivo(true);
            vuoto.setQuantitaStock(10);
            vuoto.setDisponibilita("Disponibile");
            req.setAttribute("prodotto", vuoto);
            req.setAttribute("categoriaFiltro", req.getParameter("categoria"));
            req.getRequestDispatcher("/WEB-INF/views/admin/nuovo-prodotto.jsp").forward(req, resp);
            return;
        }

        String categoria = req.getParameter("categoria");
        try {
            List<Prodotto> prodotti = prodottoService.getTuttiProdottiAdmin(categoria);
            req.setAttribute("prodotti", prodotti);
            req.setAttribute("categoriaSelezionata", categoria != null ? categoria.trim().toLowerCase() : "");
            req.getRequestDispatcher("/WEB-INF/views/admin/prodotti.jsp").forward(req, resp);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Errore DB nel caricamento elenco prodotti admin", e);
            req.setAttribute("errore", AdminRequestHelper.messaggioErroreDatabase(e));
            req.getRequestDispatcher("/WEB-INF/views/admin/prodotti.jsp").forward(req, resp);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!AdminRequestHelper.isSessioneAutenticata(req)) {
            resp.sendRedirect(req.getContextPath() + "/admin/login");
            return;
        }
        req.setCharacterEncoding("UTF-8");

        String servletPath = req.getServletPath();
        if ("/admin/prodotti/nuovo".equals(servletPath)) {
            gestisciCreazione(req, resp);
        } else if ("/admin/prodotti/elimina".equals(servletPath)) {
            gestisciEliminazione(req, resp);
        } else if ("/admin/prodotti/toggle".equals(servletPath)) {
            gestisciToggleAttivo(req, resp);
        } else {
            resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
        }
    }

    private void gestisciCreazione(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        Prodotto bozza = new Prodotto();
        String categoriaFiltro = req.getParameter("categoriaFiltro");
        try {
            bozza = AdminRequestHelper.parseProdottoDaForm(req);
            prodottoService.creaProdotto(bozza);
            resp.sendRedirect(AdminRequestHelper.buildListaRedirect(
                    req.getContextPath(), "msg", "created", categoriaFiltro));
        } catch (ValidationException e) {
            AdminRequestHelper.ripopolaProdottoDaRequest(bozza, req);
            req.setAttribute("errore", e.getMessage());
            req.setAttribute("prodotto", bozza);
            req.setAttribute("categoriaFiltro", categoriaFiltro);
            req.getRequestDispatcher("/WEB-INF/views/admin/nuovo-prodotto.jsp").forward(req, resp);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Errore DB durante creazione prodotto", e);
            AdminRequestHelper.ripopolaProdottoDaRequest(bozza, req);
            req.setAttribute("errore", AdminRequestHelper.messaggioErroreDatabase(e));
            req.setAttribute("prodotto", bozza);
            req.setAttribute("categoriaFiltro", categoriaFiltro);
            req.getRequestDispatcher("/WEB-INF/views/admin/nuovo-prodotto.jsp").forward(req, resp);
        }
    }

    private void gestisciEliminazione(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        String idParam = req.getParameter("id");
        String categoriaFiltro = req.getParameter("categoriaFiltro");
        try {
            long id = Long.parseLong(idParam != null ? idParam.trim() : "");
            prodottoService.eliminaProdotto(id);
            resp.sendRedirect(AdminRequestHelper.buildListaRedirect(
                    req.getContextPath(), "msg", "deleted", categoriaFiltro));
        } catch (NumberFormatException | ValidationException e) {
            resp.sendRedirect(AdminRequestHelper.buildListaRedirect(
                    req.getContextPath(), "err", "invalid_id", categoriaFiltro));
        } catch (NotFoundException e) {
            resp.sendRedirect(AdminRequestHelper.buildListaRedirect(
                    req.getContextPath(), "err", "not_found", categoriaFiltro));
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Errore DB durante eliminazione prodotto ID=" + idParam, e);
            resp.sendRedirect(AdminRequestHelper.buildListaRedirect(
                    req.getContextPath(), "err", "db_error", categoriaFiltro));
        }
    }

    private void gestisciToggleAttivo(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        String idParam = req.getParameter("id");
        String attivoParam = req.getParameter("attivo");
        String categoriaFiltro = req.getParameter("categoriaFiltro");
        try {
            long id = Long.parseLong(idParam != null ? idParam.trim() : "");
            boolean nuovoStato = "true".equalsIgnoreCase(attivoParam);
            prodottoService.impostaAttivo(id, nuovoStato);
            resp.sendRedirect(AdminRequestHelper.buildListaRedirect(
                    req.getContextPath(), "msg", nuovoStato ? "activated" : "deactivated", categoriaFiltro));
        } catch (NumberFormatException | ValidationException e) {
            resp.sendRedirect(AdminRequestHelper.buildListaRedirect(
                    req.getContextPath(), "err", "invalid_id", categoriaFiltro));
        } catch (NotFoundException e) {
            resp.sendRedirect(AdminRequestHelper.buildListaRedirect(
                    req.getContextPath(), "err", "not_found", categoriaFiltro));
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Errore DB durante cambio stato attivo ID=" + idParam, e);
            resp.sendRedirect(AdminRequestHelper.buildListaRedirect(
                    req.getContextPath(), "err", "db_error", categoriaFiltro));
        }
    }
}
