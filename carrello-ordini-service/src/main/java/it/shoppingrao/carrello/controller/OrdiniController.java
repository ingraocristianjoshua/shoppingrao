package it.shoppingrao.carrello.controller;

import it.shoppingrao.carrello.model.Ordine;
import it.shoppingrao.carrello.service.OrdineService;
import it.shoppingrao.carrello.xml.XmlSerializerService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controller REST per checkout e consultazione dello storico ordini in formato XML.
 */
@RestController
@RequestMapping(value = "/api/ordini", produces = MediaType.APPLICATION_XML_VALUE)
public class OrdiniController {

    private final OrdineService ordineService;
    private final XmlSerializerService xmlSerializerService;

    public OrdiniController(OrdineService ordineService, XmlSerializerService xmlSerializerService) {
        this.ordineService = ordineService;
        this.xmlSerializerService = xmlSerializerService;
    }

    @PostMapping("/checkout")
    public ResponseEntity<String> checkout() {
        Ordine ordine = ordineService.eseguiCheckout();
        return ResponseEntity.status(HttpStatus.CREATED)
                .contentType(MediaType.APPLICATION_XML)
                .body(xmlSerializerService.serializeOrdineConfermato(ordine));
    }

    @GetMapping
    public ResponseEntity<String> getStoricoOrdini() {
        List<Ordine> ordini = ordineService.getStoricoOrdini();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .body(xmlSerializerService.serializeOrdini(ordini));
    }

    @GetMapping("/{idOrdine}")
    public ResponseEntity<String> getDettaglioOrdine(@PathVariable Long idOrdine) {
        Ordine ordine = ordineService.getDettaglioOrdine(idOrdine);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .body(xmlSerializerService.serializeOrdineDettaglio(ordine));
    }
}
