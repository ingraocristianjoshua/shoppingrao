package it.shoppingrao.carrello.service;

import it.shoppingrao.carrello.client.CatalogoProdottiPort;
import it.shoppingrao.carrello.client.ProdottoEsternoDto;
import it.shoppingrao.carrello.dto.OrdineDettaglioDto;
import it.shoppingrao.carrello.dto.OrdineRiepilogoDto;
import it.shoppingrao.carrello.exception.RichiestaNonValidaException;
import it.shoppingrao.carrello.exception.RisorsaNonTrovataException;
import it.shoppingrao.carrello.model.CarrelloElemento;
import it.shoppingrao.carrello.model.Ordine;
import it.shoppingrao.carrello.model.Utente;
import it.shoppingrao.carrello.repository.CarrelloElementoRepository;
import it.shoppingrao.carrello.repository.OrdineRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrdineServiceTest {

    private List<CarrelloElemento> carrello;
    private Map<Long, ProdottoEsternoDto> catalogo;
    private AtomicBoolean carrelloSvuotato;
    private OrdineService ordineService;

    @BeforeEach
    void setUp() {
        carrello = new ArrayList<>();
        catalogo = new HashMap<>();
        carrelloSvuotato = new AtomicBoolean(false);
        Utente guest = new Utente();
        guest.setId(1L);
        guest.setUsername("guest");

        CarrelloElementoRepository carrelloRepoProxy = (CarrelloElementoRepository) Proxy.newProxyInstance(
                CarrelloElementoRepository.class.getClassLoader(),
                new Class<?>[]{CarrelloElementoRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "findByUtenteIdOrderByIdAsc" -> List.copyOf(carrello);
                    case "save" -> args[0];
                    case "deleteByUtenteId" -> {
                        carrello.clear();
                        carrelloSvuotato.set(true);
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );

        OrdineRepository ordineRepoProxy = (OrdineRepository) Proxy.newProxyInstance(
                OrdineRepository.class.getClassLoader(),
                new Class<?>[]{OrdineRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "save" -> {
                        Ordine o = (Ordine) args[0];
                        o.setId(77L);
                        yield o;
                    }
                    case "findRiepiloghiByUtenteId" -> List.of(
                            new OrdineRiepilogoDto(1L, LocalDateTime.now(), "SPEDITO", new BigDecimal("50.00"), 2)
                    );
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
                throw new RisorsaNonTrovataException("Prodotto #" + id + " non trovato");
            }
            return dto;
        };

        ordineService = new OrdineService(ordineRepoProxy, carrelloRepoProxy, utenteServiceStub, catalogoPort);
    }

    @Test
    void eseguiCheckout_carrelloVuoto_lanciaEccezione() {
        assertThrows(RichiestaNonValidaException.class, () -> ordineService.eseguiCheckout());
    }

    @Test
    void eseguiCheckout_calcolaTotaleESvuotaCarrello() {
        CarrelloElemento item1 = new CarrelloElemento();
        item1.setIdProdotto(1L);
        item1.setNome("Libro A");
        item1.setPrezzoUnitario(new BigDecimal("12.50"));
        item1.setQuantita(2);
        item1.setImmagine("immagini/libro_1984.png");

        CarrelloElemento item2 = new CarrelloElemento();
        item2.setIdProdotto(2L);
        item2.setNome("Libro B");
        item2.setPrezzoUnitario(new BigDecimal("10.00"));
        item2.setQuantita(1);
        item2.setImmagine("immagini/libro_sapiens.png");

        carrello.add(item1);
        carrello.add(item2);
        catalogo.put(1L, new ProdottoEsternoDto(1L, "Libro A", new BigDecimal("12.50"), "immagini/libro_1984.png", "Disponibile"));
        catalogo.put(2L, new ProdottoEsternoDto(2L, "Libro B", new BigDecimal("10.00"), "immagini/libro_sapiens.png", "Disponibile"));

        OrdineDettaglioDto salvato = ordineService.eseguiCheckout();

        assertEquals(77L, salvato.idOrdine());
        assertEquals(new BigDecimal("35.00"), salvato.totaleComplessivo());
        assertEquals(2, salvato.elementi().size());
        assertTrue(carrelloSvuotato.get());
        assertTrue(carrello.isEmpty());
    }

    @Test
    void eseguiCheckout_prezzoCambiato_aggiornaCarrelloEAvvisaUtente() {
        CarrelloElemento item = new CarrelloElemento();
        item.setIdProdotto(1L);
        item.setNome("Libro A");
        item.setPrezzoUnitario(new BigDecimal("12.50"));
        item.setQuantita(1);
        item.setImmagine("immagini/libro_1984.png");
        carrello.add(item);

        catalogo.put(1L, new ProdottoEsternoDto(1L, "Libro A", new BigDecimal("15.00"), "immagini/libro_1984.png", "Disponibile"));

        RichiestaNonValidaException ex = assertThrows(RichiestaNonValidaException.class, () -> ordineService.eseguiCheckout());
        assertTrue(ex.getMessage().contains("prezzi sono cambiati"));
        assertEquals(new BigDecimal("15.00"), item.getPrezzoUnitario());
    }

    @Test
    void eseguiCheckout_prodottoRimossoOEsaurito_bloccaOrdine() {
        CarrelloElemento item = new CarrelloElemento();
        item.setIdProdotto(99L);
        item.setNome("Prodotto Vecchio");
        item.setPrezzoUnitario(new BigDecimal("20.00"));
        item.setQuantita(1);
        item.setImmagine("immagini/smartphone.png");
        carrello.add(item);

        assertThrows(RichiestaNonValidaException.class, () -> ordineService.eseguiCheckout());

        catalogo.put(99L, new ProdottoEsternoDto(99L, "Prodotto Vecchio", new BigDecimal("20.00"), "immagini/smartphone.png", "Non disponibile"));
        assertThrows(RichiestaNonValidaException.class, () -> ordineService.eseguiCheckout());
    }

    @Test
    void getStoricoOrdini_restituisceRiepiloghiSnelli() {
        List<OrdineRiepilogoDto> list = ordineService.getStoricoOrdini();
        assertEquals(1, list.size());
        assertEquals(2L, list.get(0).numeroArticoli());
    }

    @Test
    void getDettaglioOrdine_idNonValido_lanciaEccezione() {
        assertThrows(RichiestaNonValidaException.class, () -> ordineService.getDettaglioOrdine(0L));
        assertThrows(RichiestaNonValidaException.class, () -> ordineService.getDettaglioOrdine(-5L));
    }
}
