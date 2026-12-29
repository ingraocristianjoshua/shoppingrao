package it.shoppingrao.carrello.controller;

import it.shoppingrao.carrello.model.CarrelloElemento;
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
 * Produce risposte XML conformi al formato del Primo Rilascio.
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

    @GetMapping
    public ResponseEntity<String> getCarrello() {
        List<CarrelloElemento> elementi = carrelloService.getElementiCarrello();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .body(xmlSerializerService.serializeCarrello(elementi));
    }

    @PostMapping
    public ResponseEntity<String> aggiungiProdotto(
            @RequestParam Long idProdotto,
            @RequestParam(defaultValue = "1") int quantita) {
        List<CarrelloElemento> aggiornati = carrelloService.aggiungiProdotto(idProdotto, quantita);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .body(xmlSerializerService.serializeCarrello(aggiornati));
    }

    @PutMapping("/{idProdotto}")
    public ResponseEntity<String> aggiornaQuantita(
            @PathVariable Long idProdotto,
            @RequestParam int quantita) {
        List<CarrelloElemento> aggiornati = carrelloService.aggiornaQuantita(idProdotto, quantita);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .body(xmlSerializerService.serializeCarrello(aggiornati));
    }

    @DeleteMapping("/{idProdotto}")
    public ResponseEntity<String> rimuoviProdotto(@PathVariable Long idProdotto) {
        List<CarrelloElemento> aggiornati = carrelloService.rimuoviProdotto(idProdotto);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .body(xmlSerializerService.serializeCarrello(aggiornati));
    }
}
