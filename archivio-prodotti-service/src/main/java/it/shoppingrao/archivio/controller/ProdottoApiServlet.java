package it.shoppingrao.archivio.controller;

import it.shoppingrao.archivio.config.AppContextListener;
import it.shoppingrao.archivio.model.Prodotto;
import it.shoppingrao.archivio.service.NotFoundException;
import it.shoppingrao.archivio.service.ProdottoService;
import it.shoppingrao.archivio.service.ValidationException;
import it.shoppingrao.archivio.util.XmlResponseBuilder;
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
 * API Pubbliche XML (senza autenticazione):
 * - GET /api/prodotti[?limit=N]                       -> tutti i prodotti pubblici XML (N opzionale, 1..50)
 * - GET /api/prodotti?categoria=elettronica[&limit=N] -> elenco casuale per categoria (default api.random.limit=15, 1..50)
 * - GET /api/prodotti/{id}                            -> dettaglio singolo prodotto XML
 *
 * Il pattern "/api/prodotti/*" cattura sia la radice (pathInfo null o "/")
 * sia i percorsi con ID (es. pathInfo = "/3").
 */
@WebServlet("/api/prodotti/*")
public class ProdottoApiServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(ProdottoApiServlet.class.getName());
    private ProdottoService prodottoService;

    @Override
    public void init() throws ServletException {
        this.prodottoService = AppContextListener.getProdottoService(getServletContext());
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/xml; charset=UTF-8");

        String pathInfo = req.getPathInfo();
        try {
            // Distingue tra lista casuale per categoria e dettaglio singolo per ID
            if (pathInfo == null || "/".equals(pathInfo)) {
                gestisciElencoProdotti(req, resp);
            } else {
                gestisciSingoloProdotto(pathInfo, resp);
            }
        } catch (ValidationException e) {
            // Errori sui parametri di input -> HTTP 400 Bad Request in XML
            inviaErroreXml(resp, HttpServletResponse.SC_BAD_REQUEST, "BAD_REQUEST", e.getMessage());
        } catch (NotFoundException e) {
            // Risorsa inesistente -> HTTP 404 Not Found in XML
            inviaErroreXml(resp, HttpServletResponse.SC_NOT_FOUND, "NOT_FOUND", e.getMessage());
        } catch (SQLException e) {
            // Log completo lato server senza esporre dettagli SQL al client
            LOGGER.log(Level.SEVERE, "Errore DB durante gestione API prodotti", e);
            inviaErroreXml(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "DB_ERROR",
                    "Errore di accesso al database prodotti.");
        }
    }

    private void gestisciElencoProdotti(HttpServletRequest req, HttpServletResponse resp)
            throws SQLException, IOException {
        String categoria = req.getParameter("categoria");
        Integer limit = parseLimit(req.getParameter("limit"));
        List<Prodotto> prodotti;
        String categoriaXml;
        if (categoria == null || categoria.isBlank()) {
            prodotti = prodottoService.getTuttiProdottiPubblici();
            if (limit != null) {
                prodotti = prodotti.stream().limit(limit).toList();
            }
            categoriaXml = "tutte";
        } else {
            prodotti = prodottoService.getProdottiCasualiPerCategoria(categoria, limit);
            categoriaXml = categoria.trim().toLowerCase();
        }

        String xml = XmlResponseBuilder.buildProdottiCategoriaXml(categoriaXml, prodotti);
        resp.setStatus(HttpServletResponse.SC_OK);
        resp.getWriter().write(xml);
    }

    private Integer parseLimit(String limitParam) {
        if (limitParam == null || limitParam.isBlank()) {
            return null;
        }
        try {
            int limit = Integer.parseInt(limitParam.trim());
            if (limit <= 0 || limit > 50) {
                throw new ValidationException("Il parametro 'limit' deve essere compreso tra 1 e 50.");
            }
            return limit;
        } catch (NumberFormatException e) {
            throw new ValidationException("Il parametro 'limit' deve essere un numero intero valido.");
        }
    }

    private void gestisciSingoloProdotto(String pathInfo, HttpServletResponse resp)
            throws SQLException, IOException {
        String rawId = pathInfo.startsWith("/") ? pathInfo.substring(1) : pathInfo;
        if (rawId.contains("/") || rawId.isBlank()) {
            throw new ValidationException("Percorso non valido. Usa /api/prodotti/{id}.");
        }

        long id;
        try {
            id = Long.parseLong(rawId.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("ID prodotto non valido: '" + rawId + "'.");
        }

        Prodotto prodotto = prodottoService.getProdottoPubblicoById(id);
        String xml = XmlResponseBuilder.buildSingoloProdottoXml(prodotto);
        resp.setStatus(HttpServletResponse.SC_OK);
        resp.getWriter().write(xml);
    }

    private void inviaErroreXml(HttpServletResponse resp, int status, String codice, String messaggio)
            throws IOException {
        resp.setStatus(status);
        resp.getWriter().write(XmlResponseBuilder.buildErroreXml(codice, messaggio));
    }
}
