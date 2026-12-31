package it.shoppingrao.carrello.service;

import it.shoppingrao.carrello.client.CatalogoProdottiPort;
import it.shoppingrao.carrello.client.ProdottoEsternoDto;
import it.shoppingrao.carrello.dto.CarrelloElementoDto;
import it.shoppingrao.carrello.dto.CarrelloSyncResult;
import it.shoppingrao.carrello.exception.RichiestaNonValidaException;
import it.shoppingrao.carrello.exception.RisorsaNonTrovataException;
import it.shoppingrao.carrello.exception.ServizioEsternoException;
import it.shoppingrao.carrello.model.CarrelloElemento;
import it.shoppingrao.carrello.model.Utente;
import it.shoppingrao.carrello.repository.CarrelloElementoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CarrelloServiceTest {

    private Map<Long, CarrelloElemento> store;
    private Map<Long, ProdottoEsternoDto> catalogo;
    private CarrelloService carrelloService;
    private Utente guest;

    @BeforeEach
    void setUp() {
        store = new HashMap<>();
        catalogo = new HashMap<>();
        guest = new Utente();
        guest.setId(1L);
        guest.setUsername("guest");

        CarrelloElementoRepository repoProxy = (CarrelloElementoRepository) Proxy.newProxyInstance(
                CarrelloElementoRepository.class.getClassLoader(),
                new Class<?>[]{CarrelloElementoRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "findByUtenteIdOrderByIdAsc" -> new ArrayList<>(store.values());
                    case "findByUtenteIdAndIdProdotto" -> Optional.ofNullable(store.get((Long) args[1]));
                    case "save" -> {
                        CarrelloElemento el = (CarrelloElemento) args[0];
                        store.put(el.getIdProdotto(), el);
                        yield el;
                    }
                    case "delete" -> {
                        CarrelloElemento el = (CarrelloElemento) args[0];
                        store.remove(el.getIdProdotto());
                        yield null;
                    }
                    case "deleteByUtenteId" -> {
                        store.clear();
                        yield null;
                    }
                    case "flush" -> null;
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );

        UtenteService utenteServiceStub = new UtenteService(null, null, null, null, null) {
            @Override
            public Utente getUtenteCorrente() {
                return guest;
            }
        };

        CatalogoProdottiPort catalogoPort = id -> {
            ProdottoEsternoDto dto = catalogo.get(id);
            if (dto == null) {
                throw new RisorsaNonTrovataException("Non trovato");
            }
            return dto;
        };

        carrelloService = new CarrelloService(repoProxy, utenteServiceStub, catalogoPort);
    }

    @Test
    void aggiungiProdotto_nuovoArticolo_salvaConDatiAutorevoli() {
        catalogo.put(1L, new ProdottoEsternoDto(
                1L, "iPhone 16 Pro Max", new BigDecimal("1489.00"), "immagini/smartphone.png", "Disponibile"));

        List<CarrelloElementoDto> result = carrelloService.aggiungiProdotto(1L, 2);

        assertEquals(1, result.size());
        assertEquals(2, result.get(0).quantita());
        assertEquals(new BigDecimal("1489.00"), result.get(0).prezzoUnitario());
    }

    @Test
    void aggiungiProdotto_nonDisponibile_lanciaEccezione() {
        catalogo.put(9L, new ProdottoEsternoDto(
                9L, "Prodotto Esaurito", new BigDecimal("50.00"), "immagini/x.png", "Non disponibile"));

        assertThrows(RichiestaNonValidaException.class, () -> carrelloService.aggiungiProdotto(9L, 1));
    }

    @Test
    void aggiungiProdotto_superaLimite99_lanciaEccezioneSenzaTroncare() {
        catalogo.put(1L, new ProdottoEsternoDto(
                1L, "Cuffie", new BigDecimal("99.00"), "immagini/cuffie.png", "Disponibile"));
        CarrelloElemento esistente = new CarrelloElemento();
        esistente.setUtente(guest);
        esistente.setIdProdotto(1L);
        esistente.setQuantita(98);
        store.put(1L, esistente);

        RichiestaNonValidaException ex = assertThrows(
                RichiestaNonValidaException.class,
                () -> carrelloService.aggiungiProdotto(1L, 2)
        );
        assertEquals("Quantità massima raggiunta (99) per il prodotto 'Cuffie'.", ex.getMessage());
    }

    @Test
    void aggiornaQuantita_riallineaPrezzoERifiutaNonDisponibile() {
        CarrelloElemento esistente = new CarrelloElemento();
        esistente.setUtente(guest);
        esistente.setIdProdotto(5L);
        esistente.setNome("Vecchio nome");
        esistente.setPrezzoUnitario(new BigDecimal("10.00"));
        esistente.setQuantita(1);
        store.put(5L, esistente);

        catalogo.put(5L, new ProdottoEsternoDto(
                5L, "Nuovo nome", new BigDecimal("15.50"), "immagini/tablet.png", "Disponibile"));

        List<CarrelloElementoDto> updated = carrelloService.aggiornaQuantita(5L, 3);
        assertEquals(3, updated.get(0).quantita());
        assertEquals("Nuovo nome", updated.get(0).nome());
        assertEquals(new BigDecimal("15.50"), updated.get(0).prezzoUnitario());

        catalogo.put(5L, new ProdottoEsternoDto(
                5L, "Nuovo nome", new BigDecimal("15.50"), "immagini/tablet.png", "Non disponibile"));
        assertThrows(RichiestaNonValidaException.class, () -> carrelloService.aggiornaQuantita(5L, 4));
    }

    @Test
    void aggiornaQuantita_fuoriIntervallo_lanciaEccezione() {
        assertThrows(RichiestaNonValidaException.class, () -> carrelloService.aggiornaQuantita(1L, 0));
        assertThrows(RichiestaNonValidaException.class, () -> carrelloService.aggiornaQuantita(1L, 100));
    }

    @Test
    void svuotaCarrello_rimuoveTuttiGliArticoli() {
        CarrelloElemento el = new CarrelloElemento();
        el.setIdProdotto(1L);
        store.put(1L, el);

        List<CarrelloElementoDto> result = carrelloService.svuotaCarrello();
        assertTrue(result.isEmpty());
        assertTrue(store.isEmpty());
    }

    @Test
    void rimuoviProdotto_nonPresente_lanciaNotFound() {
        assertThrows(RisorsaNonTrovataException.class, () -> carrelloService.rimuoviProdotto(999L));
    }

    @Test
    void getElementiCarrelloSincronizzati_riallineaPrezzoNomeEImmagine() {
        CarrelloElemento esistente = new CarrelloElemento();
        esistente.setUtente(guest);
        esistente.setIdProdotto(1L);
        esistente.setNome("Vecchio nome");
        esistente.setPrezzoUnitario(new BigDecimal("100.00"));
        esistente.setImmagine("immagini/vecchia.png");
        esistente.setQuantita(2);
        store.put(1L, esistente);

        catalogo.put(1L, new ProdottoEsternoDto(
                1L, "Nuovo nome", new BigDecimal("89.90"), "immagini/nuova.png", "Disponibile"));

        CarrelloSyncResult result = carrelloService.getElementiCarrelloSincronizzati();

        assertEquals(1, result.elementi().size());
        assertEquals("Nuovo nome", result.elementi().get(0).nome());
        assertEquals(new BigDecimal("89.90"), result.elementi().get(0).prezzoUnitario());
        assertEquals("immagini/nuova.png", result.elementi().get(0).immagine());
        assertEquals(new BigDecimal("89.90"), store.get(1L).getPrezzoUnitario());
        assertTrue(result.idsNonDisponibili().isEmpty());
        assertEquals(1, result.avvisi().size());
        assertTrue(result.avvisi().get(0).contains("100.00 €"));
        assertTrue(result.avvisi().get(0).contains("89.90 €"));
    }

    @Test
    void getElementiCarrelloSincronizzati_segnalaNonDisponibileERimossoSenzaEliminarli() {
        CarrelloElemento esaurito = new CarrelloElemento();
        esaurito.setUtente(guest);
        esaurito.setIdProdotto(2L);
        esaurito.setNome("Prodotto Esaurito");
        esaurito.setPrezzoUnitario(new BigDecimal("20.00"));
        esaurito.setQuantita(1);
        store.put(2L, esaurito);

        CarrelloElemento rimosso = new CarrelloElemento();
        rimosso.setUtente(guest);
        rimosso.setIdProdotto(3L);
        rimosso.setNome("Prodotto Rimosso");
        rimosso.setPrezzoUnitario(new BigDecimal("30.00"));
        rimosso.setQuantita(1);
        store.put(3L, rimosso);

        catalogo.put(2L, new ProdottoEsternoDto(
                2L, "Prodotto Esaurito", new BigDecimal("25.00"), "immagini/x.png", "Non disponibile"));

        CarrelloSyncResult result = carrelloService.getElementiCarrelloSincronizzati();

        assertEquals(2, result.elementi().size());
        assertEquals(new BigDecimal("25.00"), store.get(2L).getPrezzoUnitario());
        assertTrue(result.idsNonDisponibili().contains(2L));
        assertTrue(result.idsNonDisponibili().contains(3L));
        assertEquals(2, result.avvisi().size());
    }

    @Test
    void getElementiCarrelloSincronizzati_servizioEsternoNonRaggiungibile_degradaADatiLocali() {
        CarrelloElemento esistente = new CarrelloElemento();
        esistente.setUtente(guest);
        esistente.setIdProdotto(7L);
        esistente.setNome("Prodotto Locale");
        esistente.setPrezzoUnitario(new BigDecimal("49.00"));
        esistente.setQuantita(1);
        store.put(7L, esistente);

        CarrelloElementoRepository repoProxy = (CarrelloElementoRepository) Proxy.newProxyInstance(
                CarrelloElementoRepository.class.getClassLoader(),
                new Class<?>[]{CarrelloElementoRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "findByUtenteIdOrderByIdAsc" -> new ArrayList<>(store.values());
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );
        UtenteService utenteServiceStub = new UtenteService(null, null, null, null, null) {
            @Override
            public Utente getUtenteCorrente() {
                return guest;
            }
        };
        CatalogoProdottiPort offlinePort = id -> {
            throw new ServizioEsternoException("Archivio offline");
        };
        CarrelloService serviceOffline = new CarrelloService(repoProxy, utenteServiceStub, offlinePort);

        CarrelloSyncResult result = serviceOffline.getElementiCarrelloSincronizzati();

        assertEquals(1, result.elementi().size());
        assertEquals(new BigDecimal("49.00"), result.elementi().get(0).prezzoUnitario());
        assertTrue(result.idsNonDisponibili().isEmpty());
        assertEquals(1, result.avvisi().size());
    }
}
