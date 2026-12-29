package it.shoppingrao.archivio.controller;

import it.shoppingrao.archivio.model.Prodotto;
import it.shoppingrao.archivio.service.ValidationException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Set;

/**
 * Utility condivisa tra i controller Admin per verificare la sessione e mappare i parametri del form.
 */
final class AdminRequestHelper {

    private AdminRequestHelper() {
    }

    static boolean isSessioneAutenticata(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session != null && Boolean.TRUE.equals(session.getAttribute("loggedIn"));
    }

    static Prodotto parseProdottoDaForm(HttpServletRequest req) {
        Prodotto p = new Prodotto();
        popolaCampiBase(p, req);

        String prezzoRaw = req.getParameter("prezzo");
        if (prezzoRaw == null || prezzoRaw.isBlank()) {
            throw new ValidationException("Il prezzo è obbligatorio.");
        }
        try {
            p.setPrezzo(new BigDecimal(prezzoRaw.trim().replace(',', '.')));
        } catch (NumberFormatException e) {
            throw new ValidationException("Formato prezzo non valido: '" + prezzoRaw + "'.");
        }

        String stockRaw = req.getParameter("quantitaStock");
        if (stockRaw == null || stockRaw.isBlank()) {
            p.setQuantitaStock(0);
        } else {
            try {
                p.setQuantitaStock(Integer.parseInt(stockRaw.trim()));
            } catch (NumberFormatException e) {
                throw new ValidationException("Formato quantità stock non valido: '" + stockRaw + "'.");
            }
        }
        return p;
    }

    /**
     * Ripopola tutti i campi del bean Prodotto dalla richiesta HTTP in caso di errore di validazione
     * o persistenza, preservando anche il flag 'attivo' e gli input numerici validi.
     */
    static void ripopolaProdottoDaRequest(Prodotto p, HttpServletRequest req) {
        popolaCampiBase(p, req);

        String prezzoRaw = req.getParameter("prezzo");
        if (prezzoRaw != null && !prezzoRaw.isBlank()) {
            try {
                p.setPrezzo(new BigDecimal(prezzoRaw.trim().replace(',', '.')));
            } catch (NumberFormatException ignored) {
                p.setPrezzo(null);
            }
        }

        String stockRaw = req.getParameter("quantitaStock");
        if (stockRaw != null && !stockRaw.isBlank()) {
            try {
                p.setQuantitaStock(Integer.parseInt(stockRaw.trim()));
            } catch (NumberFormatException ignored) {
                p.setQuantitaStock(null);
            }
        }
    }

    private static final Set<String> CATEGORIE_FILTRO = Set.of("elettronica", "libri", "abbigliamento");

    static String buildListaRedirect(String contextPath, String key, String value, String categoriaFiltro) {
        StringBuilder url = new StringBuilder(contextPath)
                .append("/admin/prodotti?")
                .append(key).append('=').append(URLEncoder.encode(value, StandardCharsets.UTF_8));
        if (categoriaFiltro != null) {
            String normalized = categoriaFiltro.trim().toLowerCase();
            if (CATEGORIE_FILTRO.contains(normalized)) {
                url.append("&categoria=").append(URLEncoder.encode(normalized, StandardCharsets.UTF_8));
            }
        }
        return url.toString();
    }

    static String messaggioErroreDatabase(SQLException e) {
        // MySQL: errorCode 1062 / SQLState 23000 indicano violazione di vincolo UNIQUE (es. SKU duplicato)
        if (e.getErrorCode() == 1062 || "23000".equals(e.getSQLState())) {
            return "Valore duplicato (es. SKU già assegnato a un altro prodotto).";
        }
        return "Errore temporaneo durante l'operazione sul database. Riprova più tardi.";
    }

    private static void popolaCampiBase(Prodotto p, HttpServletRequest req) {
        p.setCategoria(req.getParameter("categoria"));
        p.setNome(req.getParameter("nome"));
        p.setDescrizione(req.getParameter("descrizione"));
        p.setMarca(req.getParameter("marca"));
        p.setImmagine(req.getParameter("immagine"));
        p.setDisponibilita(req.getParameter("disponibilita"));
        p.setSku(req.getParameter("sku"));
        p.setNoteInterne(req.getParameter("noteInterne"));
        p.setAttivo("on".equalsIgnoreCase(req.getParameter("attivo"))
                || "true".equalsIgnoreCase(req.getParameter("attivo")));
    }
}
