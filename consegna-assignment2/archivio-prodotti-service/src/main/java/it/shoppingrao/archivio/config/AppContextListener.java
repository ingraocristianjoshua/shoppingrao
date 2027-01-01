package it.shoppingrao.archivio.config;

import it.shoppingrao.archivio.dao.JdbcProdottoDao;
import it.shoppingrao.archivio.dao.ProdottoDao;
import it.shoppingrao.archivio.service.ProdottoService;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/**
 * Inizializza e condivide nel ServletContext le istanze singleton di DAO e Service,
 * evitando di istanziarle separatamente in ogni Servlet (wiring centralizzato Jakarta EE).
 */
@WebListener
public class AppContextListener implements ServletContextListener {

    public static final String PRODOTTO_SERVICE_ATTR = "it.shoppingrao.archivio.PRODOTTO_SERVICE";

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ProdottoDao prodottoDao = new JdbcProdottoDao();
        ProdottoService prodottoService = new ProdottoService(prodottoDao);
        sce.getServletContext().setAttribute(PRODOTTO_SERVICE_ATTR, prodottoService);
    }

    /**
     * Recupera il ProdottoService registrato dal listener nel ServletContext.
     */
    public static ProdottoService getProdottoService(ServletContext context) {
        Object attr = context.getAttribute(PRODOTTO_SERVICE_ATTR);
        if (attr instanceof ProdottoService service) {
            return service;
        }
        ProdottoService fallback = new ProdottoService(new JdbcProdottoDao());
        context.setAttribute(PRODOTTO_SERVICE_ATTR, fallback);
        return fallback;
    }
}
