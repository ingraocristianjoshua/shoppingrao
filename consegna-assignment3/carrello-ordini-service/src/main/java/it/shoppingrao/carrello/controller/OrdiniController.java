package it.shoppingrao.carrello.controller;

import it.shoppingrao.carrello.dto.OrdineDettaglioDto;
import it.shoppingrao.carrello.dto.OrdineRiepilogoDto;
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
 * I dettagli degli ordini passati seguono una struttura XML analoga a quella del carrello.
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

    /** POST /api/ordini/checkout -> crea un nuovo Ordine su DB, svuota il carrello e ritorna HTTP 201 Created. */
    @PostMapping("/checkout")
    public ResponseEntity<String> checkout() {
        OrdineDettaglioDto ordine = ordineService.eseguiCheckout();
        return ResponseEntity.status(HttpStatus.CREATED)
                .contentType(MediaType.APPLICATION_XML)
                .body(xmlSerializerService.serializeOrdineConfermato(ordine));
    }

    /** GET /api/ordini -> elenca tutti gli ordini precedenti in XML (dal più recente). */
    @GetMapping
    public ResponseEntity<String> getStoricoOrdini() {
        List<OrdineRiepilogoDto> ordini = ordineService.getStoricoOrdini();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .body(xmlSerializerService.serializeOrdini(ordini));
    }

    /** GET /api/ordini/{idOrdine} -> dettaglio XML completo di un singolo ordine. */
    @GetMapping("/{idOrdine}")
    public ResponseEntity<String> getDettaglioOrdine(@PathVariable Long idOrdine) {
        OrdineDettaglioDto ordine = ordineService.getDettaglioOrdine(idOrdine);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .body(xmlSerializerService.serializeOrdineDettaglio(ordine));
    }
}
