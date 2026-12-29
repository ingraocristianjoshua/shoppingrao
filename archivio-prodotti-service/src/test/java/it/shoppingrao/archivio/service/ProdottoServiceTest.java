package it.shoppingrao.archivio.service;

import it.shoppingrao.archivio.dao.ProdottoDao;
import it.shoppingrao.archivio.model.Prodotto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
        p.setDataAggiornamento(LocalDateTime.of(2026, 12, 29, 10, 0, 0));
        return p;
    }

    @Test
    void getProdottoPubblicoById_rifiutaProdottoDisattivo() throws SQLException {
        InMemoryProdottoDao dao = new InMemoryProdottoDao();
        dao.store.put(10L, prodottoValido(10L, false));
        ProdottoService service = new ProdottoService(dao);

        assertThrows(NotFoundException.class, () -> service.getProdottoPubblicoById(10L));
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
    void getTuttiProdottiPubblici_restituisceCategorieDiverseEscludendoDisattivi() throws SQLException {
        InMemoryProdottoDao dao = new InMemoryProdottoDao();
        Prodotto elettronica = prodottoValido(1L, true);
        Prodotto libri = prodottoValido(2L, true);
        libri.setCategoria("libri");
        Prodotto disattivo = prodottoValido(3L, false);
        disattivo.setCategoria("abbigliamento");
        dao.store.put(1L, elettronica);
        dao.store.put(2L, libri);
        dao.store.put(3L, disattivo);
        ProdottoService service = new ProdottoService(dao);

        List<Prodotto> result = service.getTuttiProdottiPubblici();

        assertEquals(2, result.size());
        assertTrue(result.stream().anyMatch(p -> "elettronica".equals(p.getCategoria())));
        assertTrue(result.stream().anyMatch(p -> "libri".equals(p.getCategoria())));
        assertFalse(result.stream().anyMatch(p -> !p.isAttivo()));
    }

    @Test
    void getProdottiCasualiPerCategoria_rifiutaCategoriaNonValida() {
        ProdottoService service = new ProdottoService(new InMemoryProdottoDao());
        assertThrows(ValidationException.class, () -> service.getProdottiCasualiPerCategoria("giocattoli", 5));
    }

    @Test
    void creaProdotto_validaPrezzoStockEDisponibilita() throws SQLException {
        InMemoryProdottoDao dao = new InMemoryProdottoDao();
        ProdottoService service = new ProdottoService(dao);

        Prodotto prezzoNegativo = prodottoValido(0L, true);
        prezzoNegativo.setPrezzo(new BigDecimal("-1.00"));
        assertThrows(ValidationException.class, () -> service.creaProdotto(prezzoNegativo));

        Prodotto stockNegativo = prodottoValido(0L, true);
        stockNegativo.setQuantitaStock(-2);
        assertThrows(ValidationException.class, () -> service.creaProdotto(stockNegativo));

        Prodotto stockZeroDisponibile = prodottoValido(0L, true);
        stockZeroDisponibile.setQuantitaStock(0);
        stockZeroDisponibile.setDisponibilita("Disponibile");
        assertThrows(ValidationException.class, () -> service.creaProdotto(stockZeroDisponibile));

        Prodotto stockZeroCoerente = prodottoValido(0L, true);
        stockZeroCoerente.setQuantitaStock(0);
        stockZeroCoerente.setDisponibilita("Non disponibile");
        long createdId = service.creaProdotto(stockZeroCoerente);
        assertTrue(createdId > 0);
    }

    @Test
    void creaProdotto_validaPercorsoImmagineSicuro() throws SQLException {
        InMemoryProdottoDao dao = new InMemoryProdottoDao();
        ProdottoService service = new ProdottoService(dao);

        Prodotto jsScheme = prodottoValido(0L, true);
        jsScheme.setImmagine("javascript:alert(1)");
        assertThrows(ValidationException.class, () -> service.creaProdotto(jsScheme));

        Prodotto traversal = prodottoValido(0L, true);
        traversal.setImmagine("immagini/../secret.png");
        assertThrows(ValidationException.class, () -> service.creaProdotto(traversal));

        Prodotto httpsOk = prodottoValido(0L, true);
        httpsOk.setImmagine("https://example.com/foto.jpg");
        assertTrue(service.creaProdotto(httpsOk) > 0);
    }

    @Test
    void aggiornaProdotto_versioneObsoleta_lanciaConflictException() {
        InMemoryProdottoDao dao = new InMemoryProdottoDao();
        Prodotto salvato = prodottoValido(1L, true);
        dao.store.put(1L, salvato);
        ProdottoService service = new ProdottoService(dao);

        Prodotto modifica = prodottoValido(1L, true);
        LocalDateTime versioneVecchia = LocalDateTime.of(2026, 12, 28, 9, 0, 0);

        assertThrows(ConflictException.class, () -> service.aggiornaProdotto(modifica, versioneVecchia));
    }

    @Test
    void impostaAttivo_aggiornaStatoOGestisceNotFound() throws SQLException {
        InMemoryProdottoDao dao = new InMemoryProdottoDao();
        dao.store.put(1L, prodottoValido(1L, true));
        ProdottoService service = new ProdottoService(dao);

        service.impostaAttivo(1L, false);
        assertFalse(dao.store.get(1L).isAttivo());

        assertThrows(NotFoundException.class, () -> service.impostaAttivo(999L, true));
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
        public boolean updateWithVersion(Prodotto prodotto, LocalDateTime expectedUpdatedAt) {
            Prodotto current = store.get(prodotto.getId());
            if (current == null) {
                return false;
            }
            if (expectedUpdatedAt != null && !expectedUpdatedAt.equals(current.getDataAggiornamento())) {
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
