package it.shoppingrao.archivio.dao;

import it.shoppingrao.archivio.model.Prodotto;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Interfaccia DAO per le operazioni di persistenza sui prodotti.
 */
public interface ProdottoDao {

    List<Prodotto> findRandomByCategoria(String categoria, int limit) throws SQLException;

    Optional<Prodotto> findById(long id) throws SQLException;

    List<Prodotto> findAll(String categoriaFilter) throws SQLException;

    long insert(Prodotto prodotto) throws SQLException;

    boolean update(Prodotto prodotto) throws SQLException;

    boolean deleteById(long id) throws SQLException;
}
