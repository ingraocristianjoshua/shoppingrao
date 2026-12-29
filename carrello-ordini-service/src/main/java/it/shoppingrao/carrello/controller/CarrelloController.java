package it.shoppingrao.carrello.controller;

import it.shoppingrao.carrello.dto.CarrelloElementoDto;
import it.shoppingrao.carrello.service.CarrelloService;
import it.shoppingrao.carrello.xml.XmlSerializerService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controller REST per la gestione persistente del carrello.
 * Produce risposte XML conformi al formato del Primo Rilascio (carrello.xsd).
 * Usa constructor injection (best practice Spring) per Service e Serializer.
 */
@RestController
@RequestMapping(value = "/api/carrello", produces = MediaType.APPLICATION_XML_VALUE)
public class CarrelloController {

    private final CarrelloService carrelloService;
    private final XmlSerializerService xmlSerializerService;

    public CarrelloController(CarrelloService carrelloService, XmlSerializerService xmlSerializerService) {
        this.carrelloService = carrelloService;
        this.xmlSerializerService = xmlSerializerService;
    }

    /** GET /api/carrello -> legge gli articoli del carrello dal DB in formato XML. */
    @GetMapping
    public ResponseEntity<String> getCarrello() {
        List<CarrelloElementoDto> elementi = carrelloService.getElementiCarrello();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .body(xmlSerializerService.serializeCarrello(elementi));
    }

    /** POST /api/carrello -> aggiunge un prodotto (recuperando i dati dal Servizio 2 via API XML). */
    @PostMapping
    public ResponseEntity<String> aggiungiProdotto(
            @RequestParam Long idProdotto,
            @RequestParam(defaultValue = "1") int quantita) {
        List<CarrelloElementoDto> aggiornati = carrelloService.aggiungiProdotto(idProdotto, quantita);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .body(xmlSerializerService.serializeCarrello(aggiornati));
    }

    /** PUT /api/carrello/{idProdotto}?quantita=N -> aggiorna la quantità sul DB e ritorna il carrello XML. */
    @PutMapping("/{idProdotto}")
    public ResponseEntity<String> aggiornaQuantita(
            @PathVariable Long idProdotto,
            @RequestParam int quantita) {
        List<CarrelloElementoDto> aggiornati = carrelloService.aggiornaQuantita(idProdotto, quantita);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .body(xmlSerializerService.serializeCarrello(aggiornati));
    }

    /** DELETE /api/carrello/{idProdotto} -> rimuove l'articolo dal DB e ritorna il carrello XML aggiornato. */
    @DeleteMapping("/{idProdotto}")
    public ResponseEntity<String> rimuoviProdotto(@PathVariable Long idProdotto) {
        List<CarrelloElementoDto> aggiornati = carrelloService.rimuoviProdotto(idProdotto);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .body(xmlSerializerService.serializeCarrello(aggiornati));
    }

    /** DELETE /api/carrello -> svuota completamente il carrello dell'utente corrente. */
    @DeleteMapping
    public ResponseEntity<String> svuotaCarrello() {
        List<CarrelloElementoDto> vuoti = carrelloService.svuotaCarrello();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .body(xmlSerializerService.serializeCarrello(vuoti));
    }
}
