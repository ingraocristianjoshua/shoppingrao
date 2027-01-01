package it.shoppingrao.archivio.dao;

import it.shoppingrao.archivio.model.Prodotto;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Interfaccia DAO per le operazioni di persistenza sui prodotti.
 */
public interface ProdottoDao {

    List<Prodotto> findRandom(int limit) throws SQLException;

    List<Prodotto> findRandomByCategoria(String categoria, int limit) throws SQLException;

    List<String> findCategorieAttive() throws SQLException;

    List<Prodotto> searchAttivi(String query, String categoriaFilter, int limit) throws SQLException;

    Optional<Prodotto> findById(long id) throws SQLException;

    List<Prodotto> findAll(String categoriaFilter) throws SQLException;

    long insert(Prodotto prodotto) throws SQLException;

    boolean update(Prodotto prodotto) throws SQLException;

    /**
     * Aggiorna il prodotto verificando che data_aggiornamento non sia cambiato (optimistic locking).
     */
    default boolean updateWithVersion(Prodotto prodotto, LocalDateTime expectedUpdatedAt) throws SQLException {
        return update(prodotto);
    }

    /**
     * Aggiorna rapidamente solo il flag attivo/disattivo di un prodotto.
     */
    default boolean updateAttivo(long id, boolean attivo) throws SQLException {
        Optional<Prodotto> opt = findById(id);
        if (opt.isEmpty()) {
            return false;
        }
        Prodotto p = opt.get();
        p.setAttivo(attivo);
        return update(p);
    }

    boolean deleteById(long id) throws SQLException;
}
