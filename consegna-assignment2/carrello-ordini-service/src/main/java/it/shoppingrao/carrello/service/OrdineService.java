package it.shoppingrao.carrello.service;

import it.shoppingrao.carrello.client.CatalogoProdottiPort;
import it.shoppingrao.carrello.client.ProdottoEsternoDto;
import it.shoppingrao.carrello.dto.CarrelloElementoDto;
import it.shoppingrao.carrello.dto.OrdineDettaglioDto;
import it.shoppingrao.carrello.dto.OrdineRiepilogoDto;
import it.shoppingrao.carrello.exception.RichiestaNonValidaException;
import it.shoppingrao.carrello.exception.RisorsaNonTrovataException;
import it.shoppingrao.carrello.model.CarrelloElemento;
import it.shoppingrao.carrello.model.Ordine;
import it.shoppingrao.carrello.model.OrdineElemento;
import it.shoppingrao.carrello.model.StatoOrdine;
import it.shoppingrao.carrello.model.Utente;
import it.shoppingrao.carrello.repository.CarrelloElementoRepository;
import it.shoppingrao.carrello.repository.OrdineRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Strato Service per il checkout transazionale e la consultazione dello storico ordini.
 * Prima di confermare un ordine rivalida disponibilità e prezzi sul Servizio 2.
 */
@Service
public class OrdineService {

    private static final String STATO_NON_DISPONIBILE = "non disponibile";

    private final OrdineRepository ordineRepository;
    private final CarrelloElementoRepository carrelloRepository;
    private final UtenteService utenteService;
    private final CatalogoProdottiPort catalogoProdottiPort;

    public OrdineService(OrdineRepository ordineRepository,
                         CarrelloElementoRepository carrelloRepository,
                         UtenteService utenteService,
                         CatalogoProdottiPort catalogoProdottiPort) {
        this.ordineRepository = ordineRepository;
        this.carrelloRepository = carrelloRepository;
        this.utenteService = utenteService;
        this.catalogoProdottiPort = catalogoProdottiPort;
    }

    /**
     * Verifica prezzi e disponibilità correnti sul Servizio 2, salva il nuovo Ordine
     * e svuota il carrello in un'unica transazione atomica.
     * Usa noRollbackFor su RichiestaNonValidaException affinché eventuali prezzi riallineati
     * nel carrello restino persistiti e visibili all'utente.
     */
    @Transactional(noRollbackFor = RichiestaNonValidaException.class)
    public OrdineDettaglioDto eseguiCheckout() {
        Utente utente = utenteService.getUtenteCorrente();
        List<CarrelloElemento> elementiCarrello = carrelloRepository.findByUtenteIdOrderByIdAsc(utente.getId());
        if (elementiCarrello.isEmpty()) {
            throw new RichiestaNonValidaException("Impossibile completare il checkout: il carrello è vuoto.");
        }

        StringBuilder prezziAggiornati = new StringBuilder();
        for (CarrelloElemento item : elementiCarrello) {
            ProdottoEsternoDto prod;
            try {
                prod = catalogoProdottiPort.getProdottoById(item.getIdProdotto());
            } catch (RisorsaNonTrovataException e) {
                throw new RichiestaNonValidaException(
                        "Il prodotto '" + item.getNome() + "' non è più disponibile nel catalogo. Rimuovilo dal carrello per procedere.");
            }
            if (STATO_NON_DISPONIBILE.equalsIgnoreCase(prod.disponibilita())) {
                throw new RichiestaNonValidaException(
                        "Il prodotto '" + prod.nome() + "' è attualmente non disponibile. Rimuovilo dal carrello per procedere.");
            }

            if (item.getPrezzoUnitario().compareTo(prod.prezzo()) != 0) {
                if (!prezziAggiornati.isEmpty()) {
                    prezziAggiornati.append(", ");
                }
                prezziAggiornati.append(prod.nome())
                        .append(" (da ").append(item.getPrezzoUnitario())
                        .append(" € a ").append(prod.prezzo()).append(" €)");
                item.setPrezzoUnitario(prod.prezzo());
            }
            item.setNome(prod.nome());
            item.setImmagine(prod.immagine());
            carrelloRepository.save(item);
        }

        if (!prezziAggiornati.isEmpty()) {
            throw new RichiestaNonValidaException(
                    "Alcuni prezzi sono cambiati e il carrello è stato aggiornato: "
                            + prezziAggiornati + ". Verifica il nuovo totale e riprova il checkout.");
        }

        Ordine ordine = new Ordine();
        ordine.setUtente(utente);
        ordine.setDataOrdine(LocalDateTime.now());
        ordine.setStato(StatoOrdine.CONFERMATO.name());

        BigDecimal totale = BigDecimal.ZERO;
        for (CarrelloElemento item : elementiCarrello) {
            OrdineElemento riga = new OrdineElemento();
            riga.setIdProdotto(item.getIdProdotto());
            riga.setNome(item.getNome());
            riga.setPrezzoUnitario(item.getPrezzoUnitario());
            riga.setQuantita(item.getQuantita());
            riga.setImmagine(item.getImmagine());
            ordine.aggiungiElemento(riga);

            totale = totale.add(item.getPrezzoUnitario().multiply(BigDecimal.valueOf(item.getQuantita())));
        }

        ordine.setTotaleComplessivo(totale);
        Ordine salvato = ordineRepository.save(ordine);

        carrelloRepository.deleteByUtenteId(utente.getId());
        return toDettaglioDto(salvato);
    }

    /**
     * Elenco storico snello: restituisce solo testata e conteggio righe senza caricare i dettagli.
     */
    @Transactional(readOnly = true)
    public List<OrdineRiepilogoDto> getStoricoOrdini() {
        Utente utente = utenteService.getUtenteCorrente();
        return ordineRepository.findRiepiloghiByUtenteId(utente.getId());
    }

    @Transactional(readOnly = true)
    public OrdineDettaglioDto getDettaglioOrdine(Long idOrdine) {
        if (idOrdine == null || idOrdine <= 0) {
            throw new RichiestaNonValidaException("ID ordine non valido.");
        }
        Utente utente = utenteService.getUtenteCorrente();
        Ordine ordine = ordineRepository.findByIdAndUtenteId(idOrdine, utente.getId())
                .orElseThrow(() -> new RisorsaNonTrovataException("Ordine #" + idOrdine + " non trovato."));
        return toDettaglioDto(ordine);
    }

    private OrdineDettaglioDto toDettaglioDto(Ordine ordine) {
        List<CarrelloElementoDto> righe = ordine.getElementi().stream()
                .map(el -> new CarrelloElementoDto(
                        el.getIdProdotto(),
                        el.getNome(),
                        el.getPrezzoUnitario(),
                        el.getQuantita(),
                        el.getImmagine()
                ))
                .toList();
        return new OrdineDettaglioDto(
                ordine.getId(),
                ordine.getDataOrdine(),
                ordine.getStato(),
                ordine.getTotaleComplessivo(),
                righe
        );
    }
}
