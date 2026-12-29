package it.shoppingrao.carrello.service;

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
 * Restituisce DTO immutabili verso il layer Controller.
 */
@Service
public class OrdineService {

    private final OrdineRepository ordineRepository;
    private final CarrelloElementoRepository carrelloRepository;
    private final UtenteService utenteService;

    public OrdineService(OrdineRepository ordineRepository,
                         CarrelloElementoRepository carrelloRepository,
                         UtenteService utenteService) {
        this.ordineRepository = ordineRepository;
        this.carrelloRepository = carrelloRepository;
        this.utenteService = utenteService;
    }

    /**
     * Converte gli elementi del carrello corrente in un nuovo Ordine persistito su DB
     * e svuota il carrello in un'unica transazione atomica.
     */
    @Transactional
    public OrdineDettaglioDto eseguiCheckout() {
        Utente utente = utenteService.getUtenteCorrente();
        List<CarrelloElemento> elementiCarrello = carrelloRepository.findByUtenteIdOrderByIdAsc(utente.getId());
        if (elementiCarrello.isEmpty()) {
            throw new RichiestaNonValidaException("Impossibile completare il checkout: il carrello è vuoto.");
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
