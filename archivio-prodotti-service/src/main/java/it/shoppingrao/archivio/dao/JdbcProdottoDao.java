package it.shoppingrao.archivio.dao;

import it.shoppingrao.archivio.config.DatabaseConnectionManager;
import it.shoppingrao.archivio.model.Prodotto;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implementazione JDBC del DAO prodotti su MySQL.
 */
public class JdbcProdottoDao implements ProdottoDao {

    private static final String SELECT_COLS =
            "id, categoria, nome, descrizione, prezzo, marca, immagine, disponibilita, " +
            "sku, quantita_stock, attivo, note_interne, data_creazione, data_aggiornamento";

    @Override
    public List<Prodotto> findRandom(int limit) throws SQLException {
        String sql = "SELECT " + SELECT_COLS + " FROM prodotti " +
                     "WHERE attivo = TRUE " +
                     "ORDER BY RAND() LIMIT ?";
        List<Prodotto> list = new ArrayList<>();
        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    @Override
    public List<Prodotto> findRandomByCategoria(String categoria, int limit) throws SQLException {
        String sql = "SELECT " + SELECT_COLS + " FROM prodotti " +
                     "WHERE LOWER(categoria) = LOWER(?) AND attivo = TRUE " +
                     "ORDER BY RAND() LIMIT ?";
        List<Prodotto> list = new ArrayList<>();
        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, categoria);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    @Override
    public List<String> findCategorieAttive() throws SQLException {
        String sql = "SELECT DISTINCT categoria FROM prodotti " +
                     "WHERE attivo = TRUE " +
                     "ORDER BY categoria ASC";
        List<String> categorie = new ArrayList<>();
        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                categorie.add(rs.getString("categoria"));
            }
        }
        return categorie;
    }

    @Override
    public List<Prodotto> searchAttivi(String query, String categoriaFilter, int limit) throws SQLException {
        boolean hasCategoria = categoriaFilter != null && !categoriaFilter.isBlank();
        String escaped = query.toLowerCase()
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
        String pattern = "%" + escaped + "%";

        String sql = "SELECT " + SELECT_COLS + " FROM prodotti " +
                     "WHERE attivo = TRUE " +
                     (hasCategoria ? "AND LOWER(categoria) = LOWER(?) " : "") +
                     "AND (LOWER(nome) LIKE ? ESCAPE '!' OR LOWER(descrizione) LIKE ? ESCAPE '!' OR LOWER(marca) LIKE ? ESCAPE '!') " +
                     "ORDER BY nome ASC, id ASC " +
                     "LIMIT ?";
        List<Prodotto> list = new ArrayList<>();
        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            if (hasCategoria) {
                ps.setString(idx++, categoriaFilter.trim());
            }
            ps.setString(idx++, pattern);
            ps.setString(idx++, pattern);
            ps.setString(idx++, pattern);
            ps.setInt(idx, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    @Override
    public Optional<Prodotto> findById(long id) throws SQLException {
        String sql = "SELECT " + SELECT_COLS + " FROM prodotti WHERE id = ?";
        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Prodotto> findAll(String categoriaFilter) throws SQLException {
        boolean hasFilter = categoriaFilter != null && !categoriaFilter.isBlank();
        String sql = "SELECT " + SELECT_COLS + " FROM prodotti " +
                     (hasFilter ? "WHERE LOWER(categoria) = LOWER(?) " : "") +
                     "ORDER BY id ASC";
        List<Prodotto> list = new ArrayList<>();
        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (hasFilter) {
                ps.setString(1, categoriaFilter.trim());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    @Override
    public long insert(Prodotto p) throws SQLException {
        String sql = "INSERT INTO prodotti " +
                     "(categoria, nome, descrizione, prezzo, marca, immagine, disponibilita, " +
                     "sku, quantita_stock, attivo, note_interne) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindCommonParams(ps, p);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long generatedId = keys.getLong(1);
                    p.setId(generatedId);
                    return generatedId;
                }
            }
        }
        throw new SQLException("Inserimento riuscito ma nessun ID generato restituito.");
    }

    @Override
    public boolean update(Prodotto p) throws SQLException {
        return updateWithVersion(p, null);
    }

    @Override
    public boolean updateWithVersion(Prodotto p, LocalDateTime expectedUpdatedAt) throws SQLException {
        boolean hasVersion = expectedUpdatedAt != null;
        String sql = "UPDATE prodotti SET " +
                     "categoria = ?, nome = ?, descrizione = ?, prezzo = ?, marca = ?, " +
                     "immagine = ?, disponibilita = ?, sku = ?, quantita_stock = ?, " +
                     "attivo = ?, note_interne = ?, data_aggiornamento = CURRENT_TIMESTAMP " +
                     "WHERE id = ?" + (hasVersion ? " AND data_aggiornamento = ?" : "");
        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindCommonParams(ps, p);
            ps.setLong(12, p.getId());
            if (hasVersion) {
                ps.setTimestamp(13, Timestamp.valueOf(expectedUpdatedAt));
            }
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean updateAttivo(long id, boolean attivo) throws SQLException {
        String sql = "UPDATE prodotti SET attivo = ?, data_aggiornamento = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, attivo);
            ps.setLong(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean deleteById(long id) throws SQLException {
        String sql = "DELETE FROM prodotti WHERE id = ?";
        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private void bindCommonParams(PreparedStatement ps, Prodotto p) throws SQLException {
        ps.setString(1, p.getCategoria());
        ps.setString(2, p.getNome());
        ps.setString(3, p.getDescrizione());
        ps.setBigDecimal(4, p.getPrezzo());
        ps.setString(5, p.getMarca());
        ps.setString(6, p.getImmagine());
        ps.setString(7, p.getDisponibilita());
        ps.setString(8, (p.getSku() == null || p.getSku().isBlank()) ? null : p.getSku().trim());
        ps.setInt(9, p.getQuantitaStock() != null ? p.getQuantitaStock() : 0);
        ps.setBoolean(10, p.isAttivo());
        ps.setString(11, p.getNoteInterne());
    }

    private Prodotto mapRow(ResultSet rs) throws SQLException {
        Prodotto p = new Prodotto();
        p.setId(rs.getLong("id"));
        p.setCategoria(rs.getString("categoria"));
        p.setNome(rs.getString("nome"));
        p.setDescrizione(rs.getString("descrizione"));
        p.setPrezzo(rs.getBigDecimal("prezzo"));
        p.setMarca(rs.getString("marca"));
        p.setImmagine(rs.getString("immagine"));
        p.setDisponibilita(rs.getString("disponibilita"));
        p.setSku(rs.getString("sku"));
        p.setQuantitaStock(rs.getInt("quantita_stock"));
        p.setAttivo(rs.getBoolean("attivo"));
        p.setNoteInterne(rs.getString("note_interne"));

        Timestamp tsCreazione = rs.getTimestamp("data_creazione");
        if (tsCreazione != null) {
            p.setDataCreazione(tsCreazione.toLocalDateTime());
        }
        Timestamp tsAggiornamento = rs.getTimestamp("data_aggiornamento");
        if (tsAggiornamento != null) {
            p.setDataAggiornamento(tsAggiornamento.toLocalDateTime());
        }
        return p;
    }
}
