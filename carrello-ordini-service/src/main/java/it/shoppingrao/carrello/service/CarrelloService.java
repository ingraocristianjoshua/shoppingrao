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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Strato Service per la gestione persistente del carrello tramite Spring Data JPA.
 * Dipende dall'astrazione CatalogoProdottiPort per interrogare il Servizio 2 via API XML.
 */
@Service
public class CarrelloService {

    private static final Logger log = LoggerFactory.getLogger(CarrelloService.class);
    public static final int MIN_QUANTITA = 1;
    public static final int MAX_QUANTITA = 99;
    private static final String STATO_NON_DISPONIBILE = "non disponibile";

    private final CarrelloElementoRepository carrelloRepository;
    private final UtenteService utenteService;
    private final CatalogoProdottiPort catalogoProdottiPort;

    public CarrelloService(CarrelloElementoRepository carrelloRepository,
                           UtenteService utenteService,
                           CatalogoProdottiPort catalogoProdottiPort) {
        this.carrelloRepository = carrelloRepository;
        this.utenteService = utenteService;
        this.catalogoProdottiPort = catalogoProdottiPort;
    }

    @Transactional(readOnly = true)
    public List<CarrelloElementoDto> getElementiCarrello() {
        Utente utente = utenteService.getUtenteCorrente();
        return toDtoList(carrelloRepository.findByUtenteIdOrderByIdAsc(utente.getId()));
    }

    /**
     * Legge il carrello e riallinea prezzi, nomi, immagini e disponibilità verso il Servizio 2.
     * Gli articoli diventati non disponibili o rimossi dal catalogo restano nel carrello ma vengono
     * segnalati; se il Servizio 2 non è raggiungibile degrada ai dati locali con un avviso.
     */
    @Transactional
    public CarrelloSyncResult getElementiCarrelloSincronizzati() {
        Utente utente = utenteService.getUtenteCorrente();
        List<CarrelloElemento> elementi = carrelloRepository.findByUtenteIdOrderByIdAsc(utente.getId());
        if (elementi.isEmpty()) {
            return new CarrelloSyncResult(List.of(), List.of(), List.of());
        }

        List<String> avvisi = new ArrayList<>();
        List<Long> idsNonDisponibili = new ArrayList<>();

        for (CarrelloElemento item : elementi) {
            ProdottoEsternoDto prodotto;
            try {
                prodotto = catalogoProdottiPort.getProdottoById(item.getIdProdotto());
            } catch (RisorsaNonTrovataException e) {
                idsNonDisponibili.add(item.getIdProdotto());
                avvisi.add("Il prodotto '" + item.getNome()
                        + "' non è più presente nel catalogo. Rimuovilo dal carrello per procedere.");
                continue;
            } catch (ServizioEsternoException e) {
                log.warn("Riallineamento carrello saltato per indisponibilità Servizio 2: {}", e.getMessage());
                avvisi.add("Servizio Archivio Prodotti temporaneamente non raggiungibile: prezzi e disponibilità mostrati potrebbero non essere aggiornati.");
                // Interrompe subito il ciclo per evitare timeout ripetuti sugli articoli rimanenti
                break;
            }

            boolean nonDisponibile = STATO_NON_DISPONIBILE.equalsIgnoreCase(prodotto.disponibilita());
            boolean modificato = false;

            if (item.getPrezzoUnitario() == null || item.getPrezzoUnitario().compareTo(prodotto.prezzo()) != 0) {
                if (!nonDisponibile) {
                    avvisi.add("Prezzo aggiornato per '" + prodotto.nome() + "' (da "
                            + formatPrezzo(item.getPrezzoUnitario()) + " € a "
                            + formatPrezzo(prodotto.prezzo()) + " €).");
                }
                item.setPrezzoUnitario(prodotto.prezzo());
                modificato = true;
            }
            if (!Objects.equals(item.getNome(), prodotto.nome())) {
                item.setNome(prodotto.nome());
                modificato = true;
            }
            if (!Objects.equals(item.getImmagine(), prodotto.immagine())) {
                item.setImmagine(prodotto.immagine());
                modificato = true;
            }
            if (modificato) {
                carrelloRepository.save(item);
            }

            if (nonDisponibile) {
                idsNonDisponibili.add(item.getIdProdotto());
                avvisi.add("Il prodotto '" + prodotto.nome()
                        + "' non è più disponibile. Rimuovilo dal carrello per procedere.");
            }
        }

        return new CarrelloSyncResult(toDtoList(elementi), avvisi, idsNonDisponibili);
    }

    /**
     * Aggiunge un prodotto al carrello (o ne incrementa la quantità se già presente).
     * Verifica disponibilità e prezzo autorevole interrogando il Servizio 2.
     */
    @Transactional
    public List<CarrelloElementoDto> aggiungiProdotto(Long idProdotto, int quantita) {
        validaIdProdotto(idProdotto);
        validaQuantita(quantita);

        ProdottoEsternoDto prodotto = catalogoProdottiPort.getProdottoById(idProdotto);
        if (STATO_NON_DISPONIBILE.equalsIgnoreCase(prodotto.disponibilita())) {
            throw new RichiestaNonValidaException("Il prodotto '" + prodotto.nome() + "' non è attualmente disponibile.");
        }

        Utente utente = utenteService.getUtenteCorrente();
        CarrelloElemento elemento = carrelloRepository
                .findByUtenteIdAndIdProdotto(utente.getId(), idProdotto)
                .orElse(null);

        if (elemento == null) {
            elemento = new CarrelloElemento();
            elemento.setUtente(utente);
            elemento.setIdProdotto(prodotto.id());
            elemento.setQuantita(quantita);
        } else {
            int nuovaQta = elemento.getQuantita() + quantita;
            if (nuovaQta > MAX_QUANTITA) {
                throw new RichiestaNonValidaException(
                        "Quantità massima raggiunta (" + MAX_QUANTITA + ") per il prodotto '" + prodotto.nome() + "'.");
            }
            elemento.setQuantita(nuovaQta);
        }

        elemento.setNome(prodotto.nome());
        elemento.setPrezzoUnitario(prodotto.prezzo());
        elemento.setImmagine(prodotto.immagine());
        carrelloRepository.save(elemento);

        return toDtoList(carrelloRepository.findByUtenteIdOrderByIdAsc(utente.getId()));
    }

    @Transactional
    public List<CarrelloElementoDto> aggiornaQuantita(Long idProdotto, int nuovaQuantita) {
        validaIdProdotto(idProdotto);
        validaQuantita(nuovaQuantita);

        ProdottoEsternoDto prodotto = catalogoProdottiPort.getProdottoById(idProdotto);
        if (STATO_NON_DISPONIBILE.equalsIgnoreCase(prodotto.disponibilita())) {
            throw new RichiestaNonValidaException("Il prodotto '" + prodotto.nome() + "' non è più disponibile.");
        }

        Utente utente = utenteService.getUtenteCorrente();
        CarrelloElemento elemento = carrelloRepository
                .findByUtenteIdAndIdProdotto(utente.getId(), idProdotto)
                .orElseThrow(() -> new RisorsaNonTrovataException(
                        "Prodotto #" + idProdotto + " non presente nel carrello."));

        elemento.setQuantita(nuovaQuantita);
        elemento.setNome(prodotto.nome());
        elemento.setPrezzoUnitario(prodotto.prezzo());
        elemento.setImmagine(prodotto.immagine());
        carrelloRepository.save(elemento);

        return toDtoList(carrelloRepository.findByUtenteIdOrderByIdAsc(utente.getId()));
    }

    @Transactional
    public List<CarrelloElementoDto> svuotaCarrello() {
        Utente utente = utenteService.getUtenteCorrente();
        carrelloRepository.deleteByUtenteId(utente.getId());
        carrelloRepository.flush();
        return List.of();
    }

    @Transactional
    public List<CarrelloElementoDto> rimuoviProdotto(Long idProdotto) {
        validaIdProdotto(idProdotto);

        Utente utente = utenteService.getUtenteCorrente();
        CarrelloElemento elemento = carrelloRepository
                .findByUtenteIdAndIdProdotto(utente.getId(), idProdotto)
                .orElseThrow(() -> new RisorsaNonTrovataException(
                        "Prodotto #" + idProdotto + " non presente nel carrello."));

        carrelloRepository.delete(elemento);
        carrelloRepository.flush();

        return toDtoList(carrelloRepository.findByUtenteIdOrderByIdAsc(utente.getId()));
    }

    private void validaIdProdotto(Long idProdotto) {
        if (idProdotto == null || idProdotto <= 0) {
            throw new RichiestaNonValidaException("ID prodotto non valido.");
        }
    }

    private void validaQuantita(int quantita) {
        if (quantita < MIN_QUANTITA || quantita > MAX_QUANTITA) {
            throw new RichiestaNonValidaException(
                    "La quantità deve essere compresa tra " + MIN_QUANTITA + " e " + MAX_QUANTITA + ".");
        }
    }

    private String formatPrezzo(BigDecimal valore) {
        if (valore == null) {
            return "0.00";
        }
        return valore.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private List<CarrelloElementoDto> toDtoList(List<CarrelloElemento> elementi) {
        return elementi.stream()
                .map(el -> new CarrelloElementoDto(
                        el.getIdProdotto(),
                        el.getNome(),
                        el.getPrezzoUnitario(),
                        el.getQuantita(),
                        el.getImmagine()
                ))
                .toList();
    }
}
