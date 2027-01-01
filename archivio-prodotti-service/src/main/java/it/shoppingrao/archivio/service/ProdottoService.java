package it.shoppingrao.archivio.service;

import it.shoppingrao.archivio.config.AppConfig;
import it.shoppingrao.archivio.dao.JdbcProdottoDao;
import it.shoppingrao.archivio.dao.ProdottoDao;
import it.shoppingrao.archivio.model.Prodotto;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Strato Service per logica applicativa e validazione dei prodotti.
 */
public class ProdottoService {

    private static final Set<String> CATEGORIE_VALIDE = Set.of("elettronica", "libri", "abbigliamento");
    private static final Pattern SAFE_IMAGE_PATH = Pattern.compile(
            "^immagini/[a-zA-Z0-9._-]+\\.(png|jpg|jpeg|webp)$|^https://[^\\s\"<>]+$",
            Pattern.CASE_INSENSITIVE
    );
    private final ProdottoDao prodottoDao;

    public ProdottoService() {
        this(new JdbcProdottoDao());
    }

    public ProdottoService(ProdottoDao prodottoDao) {
        this.prodottoDao = prodottoDao;
    }

    /**
     * Restituisce un sottoinsieme casuale di prodotti attivi su tutte le categorie.
     * Se customLimit è nullo o fuori intervallo (1..50), usa il valore in config.properties.
     */
    public List<Prodotto> getProdottiCasuali(Integer customLimit) throws SQLException {
        int limit = resolveLimit(customLimit, AppConfig.getApiRandomLimit());
        return prodottoDao.findRandom(limit);
    }

    /**
     * Restituisce un sottoinsieme casuale di prodotti attivi per la categoria richiesta.
     * Se customLimit è nullo o fuori intervallo (1..50), usa il valore in config.properties.
     */
    public List<Prodotto> getProdottiCasualiPerCategoria(String categoria, Integer customLimit) throws SQLException {
        String cat = normalizzaCategoria(categoria);
        if (!CATEGORIE_VALIDE.contains(cat)) {
            throw new ValidationException("Categoria non valida: '" + categoria + "'. Valori ammessi: elettronica, libri, abbigliamento.");
        }
        int limit = resolveLimit(customLimit, AppConfig.getApiRandomLimit());
        return prodottoDao.findRandomByCategoria(cat, limit);
    }

    /**
     * Restituisce le categorie distinte dei prodotti attivi in ordine alfabetico.
     */
    public List<String> getCategoriePubbliche() throws SQLException {
        return prodottoDao.findCategorieAttive();
    }

    /**
     * Ricerca testuale case-insensitive sui prodotti attivi con ordinamento deterministico.
     */
    public List<Prodotto> cercaProdottiPubblici(String query, String categoria, Integer customLimit) throws SQLException {
        if (query == null || query.isBlank()) {
            throw new ValidationException("Il parametro di ricerca 'q' è obbligatorio.");
        }
        String trimmed = query.trim();
        if (trimmed.length() > 100) {
            throw new ValidationException("Il testo di ricerca non può superare 100 caratteri.");
        }

        String catFilter = null;
        if (categoria != null && !categoria.isBlank() && !"tutte".equalsIgnoreCase(categoria.trim())) {
            String normalized = normalizzaCategoria(categoria);
            if (!CATEGORIE_VALIDE.contains(normalized)) {
                throw new ValidationException("Categoria non valida: '" + categoria + "'. Valori ammessi: elettronica, libri, abbigliamento.");
            }
            catFilter = normalized;
        }

        int limit = resolveLimit(customLimit, 50);
        return prodottoDao.searchAttivi(trimmed, catFilter, limit);
    }

    /**
     * Restituisce tutti i prodotti attivi di ogni categoria per GET /api/prodotti senza filtri.
     */
    public List<Prodotto> getTuttiProdottiPubblici() throws SQLException {
        return prodottoDao.findAll(null).stream()
                .filter(Prodotto::isAttivo)
                .toList();
    }

    /**
     * Recupera un singolo prodotto per ID (uso interno/admin: include anche prodotti disattivi).
     */
    public Prodotto getProdottoById(long id) throws SQLException {
        if (id <= 0) {
            throw new ValidationException("L'ID del prodotto deve essere un numero positivo.");
        }
        return prodottoDao.findById(id)
                .orElseThrow(() -> new NotFoundException("Prodotto con ID " + id + " non trovato nell'archivio."));
    }

    /**
     * Recupera un singolo prodotto attivo per ID per le API pubbliche XML.
     * I prodotti disattivati dall'amministratore non sono esposti né ordinabili.
     */
    public Prodotto getProdottoPubblicoById(long id) throws SQLException {
        Prodotto prodotto = getProdottoById(id);
        if (!prodotto.isAttivo()) {
            throw new NotFoundException("Prodotto con ID " + id + " non disponibile nell'archivio pubblico.");
        }
        return prodotto;
    }

    public List<Prodotto> getTuttiProdottiAdmin(String categoriaFilter) throws SQLException {
        String filter = (categoriaFilter != null && !categoriaFilter.isBlank())
                ? normalizzaCategoria(categoriaFilter)
                : null;
        return prodottoDao.findAll(filter);
    }

    public long creaProdotto(Prodotto prodotto) throws SQLException {
        validaProdotto(prodotto);
        return prodottoDao.insert(prodotto);
    }

    public void aggiornaProdotto(Prodotto prodotto) throws SQLException {
        aggiornaProdotto(prodotto, null);
    }

    /**
     * Aggiorna un prodotto applicando optimistic locking se expectedUpdatedAt è valorizzato.
     */
    public void aggiornaProdotto(Prodotto prodotto, LocalDateTime expectedUpdatedAt) throws SQLException {
        if (prodotto.getId() == null || prodotto.getId() <= 0) {
            throw new ValidationException("ID prodotto non valido per l'aggiornamento.");
        }
        validaProdotto(prodotto);
        boolean updated = prodottoDao.updateWithVersion(prodotto, expectedUpdatedAt);
        if (!updated) {
            if (expectedUpdatedAt != null && prodottoDao.findById(prodotto.getId()).isPresent()) {
                throw new ConflictException(
                        "Questo prodotto è stato modificato da un'altra sessione. Ricarica la pagina prima di salvare.");
            }
            throw new NotFoundException("Impossibile aggiornare: prodotto ID " + prodotto.getId() + " non trovato.");
        }
    }

    public void impostaAttivo(long id, boolean attivo) throws SQLException {
        if (id <= 0) {
            throw new ValidationException("ID prodotto non valido.");
        }
        boolean updated = prodottoDao.updateAttivo(id, attivo);
        if (!updated) {
            throw new NotFoundException("Prodotto ID " + id + " non trovato.");
        }
    }

    public void eliminaProdotto(long id) throws SQLException {
        if (id <= 0) {
            throw new ValidationException("ID prodotto non valido per l'eliminazione.");
        }
        boolean deleted = prodottoDao.deleteById(id);
        if (!deleted) {
            throw new NotFoundException("Impossibile eliminare: prodotto ID " + id + " non trovato.");
        }
    }

    private void validaProdotto(Prodotto p) {
        if (p == null) {
            throw new ValidationException("Dati prodotto mancanti.");
        }
        String cat = normalizzaCategoria(p.getCategoria());
        if (!CATEGORIE_VALIDE.contains(cat)) {
            throw new ValidationException("Categoria non valida. Scegli tra: elettronica, libri, abbigliamento.");
        }
        p.setCategoria(cat);

        if (isBlank(p.getNome())) {
            throw new ValidationException("Il nome del prodotto è obbligatorio.");
        }
        p.setNome(p.getNome().trim());

        if (isBlank(p.getDescrizione())) {
            throw new ValidationException("La descrizione del prodotto è obbligatoria.");
        }
        p.setDescrizione(p.getDescrizione().trim());

        if (p.getPrezzo() == null || p.getPrezzo().compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException("Il prezzo deve essere maggiore o uguale a zero.");
        }

        if (isBlank(p.getMarca())) {
            throw new ValidationException("La marca / editore è obbligatoria.");
        }
        p.setMarca(p.getMarca().trim());

        if (isBlank(p.getImmagine())) {
            throw new ValidationException("Il percorso dell'immagine è obbligatorio.");
        }
        String img = p.getImmagine().trim();
        if (img.contains("..") || !SAFE_IMAGE_PATH.matcher(img).matches()) {
            throw new ValidationException(
                    "Percorso immagine non valido. Usa un file locale (es. immagini/smartphone.png) oppure un URL https:// valido.");
        }
        p.setImmagine(img);

        if (isBlank(p.getDisponibilita())) {
            throw new ValidationException("Lo stato di disponibilità è obbligatorio.");
        }
        p.setDisponibilita(p.getDisponibilita().trim());

        if (p.getQuantitaStock() == null || p.getQuantitaStock() < 0) {
            throw new ValidationException("La quantità a stock non può essere negativa.");
        }
        if (p.getQuantitaStock() == 0 && !"Non disponibile".equalsIgnoreCase(p.getDisponibilita())) {
            throw new ValidationException(
                    "Con quantità a stock uguale a 0 la disponibilità deve essere impostata su 'Non disponibile'.");
        }
    }

    private int resolveLimit(Integer customLimit, int defaultLimit) {
        return (customLimit != null && customLimit > 0 && customLimit <= 50)
                ? customLimit
                : defaultLimit;
    }

    private String normalizzaCategoria(String categoria) {
        return categoria == null ? "" : categoria.trim().toLowerCase();
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
