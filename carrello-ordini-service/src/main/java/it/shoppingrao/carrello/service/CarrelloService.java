package it.shoppingrao.carrello.service;

import it.shoppingrao.carrello.client.CatalogoProdottiPort;
import it.shoppingrao.carrello.client.ProdottoEsternoDto;
import it.shoppingrao.carrello.dto.CarrelloElementoDto;
import it.shoppingrao.carrello.exception.RichiestaNonValidaException;
import it.shoppingrao.carrello.exception.RisorsaNonTrovataException;
import it.shoppingrao.carrello.model.CarrelloElemento;
import it.shoppingrao.carrello.model.Utente;
import it.shoppingrao.carrello.repository.CarrelloElementoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Strato Service per la gestione persistente del carrello tramite Spring Data JPA.
 * Dipende dall'astrazione CatalogoProdottiPort per interrogare il Servizio 2 via API XML.
 */
@Service
public class CarrelloService {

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
