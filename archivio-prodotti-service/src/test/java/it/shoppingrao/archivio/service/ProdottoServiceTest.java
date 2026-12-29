package it.shoppingrao.archivio.service;

import it.shoppingrao.archivio.dao.ProdottoDao;
import it.shoppingrao.archivio.model.Prodotto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProdottoServiceTest {

    private static Prodotto prodottoValido(long id, boolean attivo) {
        Prodotto p = new Prodotto();
        p.setId(id);
        p.setCategoria("elettronica");
        p.setNome("Prodotto Test");
        p.setDescrizione("Descrizione test");
        p.setPrezzo(new BigDecimal("49.90"));
        p.setMarca("MarcaTest");
        p.setImmagine("immagini/smartphone.png");
        p.setDisponibilita("Disponibile");
        p.setQuantitaStock(5);
        p.setAttivo(attivo);
        return p;
    }

    @Test
    void getProdottoPubblicoById_rifiutaProdottoDisattivo() throws SQLException {
        InMemoryProdottoDao dao = new InMemoryProdottoDao();
        dao.store.put(10L, prodottoValido(10L, false));
        ProdottoService service = new ProdottoService(dao);

        assertThrows(NotFoundException.class, () -> service.getProdottoPubblicoById(10L));
        // Uso admin deve comunque poter recuperare il prodotto disattivo
        assertEquals(10L, service.getProdottoById(10L).getId());
    }

    @Test
    void getProdottoPubblicoById_restituisceProdottoAttivo() throws SQLException {
        InMemoryProdottoDao dao = new InMemoryProdottoDao();
        dao.store.put(1L, prodottoValido(1L, true));
        ProdottoService service = new ProdottoService(dao);

        Prodotto result = service.getProdottoPubblicoById(1L);
        assertEquals("Prodotto Test", result.getNome());
    }

    @Test
    void getProdottiCasualiPerCategoria_rifiutaCategoriaNonValida() {
        ProdottoService service = new ProdottoService(new InMemoryProdottoDao());
        assertThrows(ValidationException.class, () -> service.getProdottiCasualiPerCategoria("giocattoli", 5));
    }

    @Test
    void creaProdotto_validaPrezzoEStock() throws SQLException {
        InMemoryProdottoDao dao = new InMemoryProdottoDao();
        ProdottoService service = new ProdottoService(dao);

        Prodotto prezzoNegativo = prodottoValido(0L, true);
        prezzoNegativo.setPrezzo(new BigDecimal("-1.00"));
        assertThrows(ValidationException.class, () -> service.creaProdotto(prezzoNegativo));

        Prodotto stockNegativo = prodottoValido(0L, true);
        stockNegativo.setQuantitaStock(-2);
        assertThrows(ValidationException.class, () -> service.creaProdotto(stockNegativo));

        long createdId = service.creaProdotto(prodottoValido(0L, true));
        assertTrue(createdId > 0);
    }

    private static class InMemoryProdottoDao implements ProdottoDao {
        final Map<Long, Prodotto> store = new HashMap<>();
        long nextId = 100L;

        @Override
        public List<Prodotto> findRandomByCategoria(String categoria, int limit) {
            return store.values().stream()
                    .filter(p -> p.isAttivo() && p.getCategoria().equalsIgnoreCase(categoria))
                    .limit(limit)
                    .toList();
        }

        @Override
        public Optional<Prodotto> findById(long id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public List<Prodotto> findAll(String categoriaFilter) {
            return List.copyOf(store.values());
        }

        @Override
        public long insert(Prodotto prodotto) {
            long id = nextId++;
            prodotto.setId(id);
            store.put(id, prodotto);
            return id;
        }

        @Override
        public boolean update(Prodotto prodotto) {
            if (!store.containsKey(prodotto.getId())) {
                return false;
            }
            store.put(prodotto.getId(), prodotto);
            return true;
        }

        @Override
        public boolean deleteById(long id) {
            return store.remove(id) != null;
        }
    }
}
