package it.shoppingrao.archivio.controller;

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

/**
 * Controller amministrazione per elencare, inserire ed eliminare prodotti.
 */
@WebServlet(urlPatterns = {"/admin/prodotti", "/admin/prodotti/nuovo", "/admin/prodotti/elimina"})
public class AdminProdottiServlet extends HttpServlet {

    private final ProdottoService prodottoService = new ProdottoService();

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
            req.setAttribute("errore", "Errore di connessione al database: " + e.getMessage());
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
        } else {
            resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
        }
    }

    private void gestisciCreazione(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        Prodotto bozza = new Prodotto();
        try {
            bozza = AdminRequestHelper.parseProdottoDaForm(req);
            prodottoService.creaProdotto(bozza);
            resp.sendRedirect(req.getContextPath() + "/admin/prodotti?msg=created");
        } catch (ValidationException e) {
            bozza.setCategoria(req.getParameter("categoria"));
            bozza.setNome(req.getParameter("nome"));
            bozza.setDescrizione(req.getParameter("descrizione"));
            bozza.setMarca(req.getParameter("marca"));
            bozza.setImmagine(req.getParameter("immagine"));
            bozza.setDisponibilita(req.getParameter("disponibilita"));
            bozza.setSku(req.getParameter("sku"));
            bozza.setNoteInterne(req.getParameter("noteInterne"));
            req.setAttribute("errore", e.getMessage());
            req.setAttribute("prodotto", bozza);
            req.getRequestDispatcher("/WEB-INF/views/admin/nuovo-prodotto.jsp").forward(req, resp);
        } catch (SQLException e) {
            req.setAttribute("errore", "Errore durante il salvataggio su DB: " + e.getMessage());
            req.setAttribute("prodotto", bozza);
            req.getRequestDispatcher("/WEB-INF/views/admin/nuovo-prodotto.jsp").forward(req, resp);
        }
    }

    private void gestisciEliminazione(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        String idParam = req.getParameter("id");
        try {
            long id = Long.parseLong(idParam != null ? idParam.trim() : "");
            prodottoService.eliminaProdotto(id);
            resp.sendRedirect(req.getContextPath() + "/admin/prodotti?msg=deleted");
        } catch (NumberFormatException | ValidationException e) {
            resp.sendRedirect(req.getContextPath() + "/admin/prodotti?err=invalid_id");
        } catch (NotFoundException e) {
            resp.sendRedirect(req.getContextPath() + "/admin/prodotti?err=not_found");
        } catch (SQLException e) {
            resp.sendRedirect(req.getContextPath() + "/admin/prodotti?err=db_error");
        }
    }
}
