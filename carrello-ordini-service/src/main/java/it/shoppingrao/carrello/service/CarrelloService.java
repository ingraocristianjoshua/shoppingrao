package it.shoppingrao.carrello.service;

import it.shoppingrao.carrello.client.ArchivioProdottiClient;
import it.shoppingrao.carrello.client.ProdottoEsternoDto;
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
 * Recupera i dati aggiornati dei prodotti comunicando esclusivamente via API XML
 * con il Servizio 2 (archivio-prodotti-service).
 */
@Service
public class CarrelloService {

    private final CarrelloElementoRepository carrelloRepository;
    private final UtenteService utenteService;
    private final ArchivioProdottiClient archivioClient;

    public CarrelloService(CarrelloElementoRepository carrelloRepository,
                           UtenteService utenteService,
                           ArchivioProdottiClient archivioClient) {
        this.carrelloRepository = carrelloRepository;
        this.utenteService = utenteService;
        this.archivioClient = archivioClient;
    }

    @Transactional(readOnly = true)
    public List<CarrelloElemento> getElementiCarrello() {
        Utente utente = utenteService.getUtenteCorrente();
        return carrelloRepository.findByUtenteIdOrderByIdAsc(utente.getId());
    }

    /**
     * Aggiunge un prodotto al carrello (o ne incrementa la quantità se già presente).
     * Verifica disponibilità e prezzo autorevole interrogando il Servizio 2.
     */
    @Transactional
    public List<CarrelloElemento> aggiungiProdotto(Long idProdotto, int quantita) {
        if (idProdotto == null || idProdotto <= 0) {
            throw new RichiestaNonValidaException("ID prodotto non valido.");
        }
        if (quantita < 1 || quantita > 99) {
            throw new RichiestaNonValidaException("La quantità deve essere compresa tra 1 e 99.");
        }

        // Recupera i dati autorevoli del prodotto tramite API HTTP dal Servizio 2
        ProdottoEsternoDto prodotto = archivioClient.getProdottoById(idProdotto);
        if ("non disponibile".equalsIgnoreCase(prodotto.disponibilita())) {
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
            if (nuovaQta > 99) {
                throw new RichiestaNonValidaException(
                        "Quantità massima raggiunta (99) per il prodotto '" + prodotto.nome() + "'.");
            }
            elemento.setQuantita(nuovaQta);
        }

        elemento.setNome(prodotto.nome());
        elemento.setPrezzoUnitario(prodotto.prezzo());
        elemento.setImmagine(prodotto.immagine());
        carrelloRepository.save(elemento);

        return carrelloRepository.findByUtenteIdOrderByIdAsc(utente.getId());
    }

    @Transactional
    public List<CarrelloElemento> aggiornaQuantita(Long idProdotto, int nuovaQuantita) {
        if (idProdotto == null || idProdotto <= 0) {
            throw new RichiestaNonValidaException("ID prodotto non valido.");
        }
        if (nuovaQuantita < 1 || nuovaQuantita > 99) {
            throw new RichiestaNonValidaException("La quantità deve essere compresa tra 1 e 99.");
        }

        Utente utente = utenteService.getUtenteCorrente();
        CarrelloElemento elemento = carrelloRepository
                .findByUtenteIdAndIdProdotto(utente.getId(), idProdotto)
                .orElseThrow(() -> new RisorsaNonTrovataException(
                        "Prodotto #" + idProdotto + " non presente nel carrello."));

        elemento.setQuantita(nuovaQuantita);
        carrelloRepository.save(elemento);

        return carrelloRepository.findByUtenteIdOrderByIdAsc(utente.getId());
    }

    @Transactional
    public List<CarrelloElemento> rimuoviProdotto(Long idProdotto) {
        if (idProdotto == null || idProdotto <= 0) {
            throw new RichiestaNonValidaException("ID prodotto non valido.");
        }

        Utente utente = utenteService.getUtenteCorrente();
        CarrelloElemento elemento = carrelloRepository
                .findByUtenteIdAndIdProdotto(utente.getId(), idProdotto)
                .orElseThrow(() -> new RisorsaNonTrovataException(
                        "Prodotto #" + idProdotto + " non presente nel carrello."));

        carrelloRepository.delete(elemento);
        carrelloRepository.flush();

        return carrelloRepository.findByUtenteIdOrderByIdAsc(utente.getId());
    }
}
