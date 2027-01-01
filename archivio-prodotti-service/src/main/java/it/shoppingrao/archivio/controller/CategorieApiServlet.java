package it.shoppingrao.archivio.controller;

import it.shoppingrao.archivio.config.AppContextListener;
import it.shoppingrao.archivio.service.ProdottoService;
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
 * API Pubblica XML (senza autenticazione) per elencare le categorie attive:
 * - GET /api/categorie
 */
@WebServlet("/api/categorie")
public class CategorieApiServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(CategorieApiServlet.class.getName());
    private ProdottoService prodottoService;

    public CategorieApiServlet() {
    }

    CategorieApiServlet(ProdottoService prodottoService) {
        this.prodottoService = prodottoService;
    }

    @Override
    public void init() throws ServletException {
        if (this.prodottoService == null) {
            this.prodottoService = AppContextListener.getProdottoService(getServletContext());
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/xml; charset=UTF-8");

        try {
            List<String> categorie = prodottoService.getCategoriePubbliche();
            String xml = XmlResponseBuilder.buildCategorieXml(categorie);
            resp.setStatus(HttpServletResponse.SC_OK);
            resp.getWriter().write(xml);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Errore DB durante recupero categorie pubbliche", e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write(XmlResponseBuilder.buildErroreXml("DB_ERROR",
                    "Errore di accesso al database prodotti."));
        }
    }
}
