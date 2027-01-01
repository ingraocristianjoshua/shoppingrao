package it.shoppingrao.carrello.controller;

import it.shoppingrao.carrello.dto.CarrelloElementoDto;
import it.shoppingrao.carrello.dto.CarrelloSyncResult;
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

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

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

    /**
     * GET /api/carrello[?sync=true|false] -> legge gli articoli del carrello dal DB in XML.
     * Con sync=true (default) riallinea prezzi e disponibilità sul Servizio 2 e segnala eventuali
     * variazioni negli header X-Carrello-Avvisi e X-Carrello-Non-Disponibili lasciando il body
     * pienamente conforme a carrello.xsd.
     */
    @GetMapping
    public ResponseEntity<String> getCarrello(@RequestParam(defaultValue = "true") boolean sync) {
        if (!sync) {
            List<CarrelloElementoDto> elementi = carrelloService.getElementiCarrello();
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_XML)
                    .body(xmlSerializerService.serializeCarrello(elementi));
        }

        CarrelloSyncResult result = carrelloService.getElementiCarrelloSincronizzati();
        ResponseEntity.BodyBuilder response = ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML);

        if (!result.avvisi().isEmpty()) {
            // Sostituisce '+' con '%20' perché il client decodifica l'header con decodeURIComponent()
            String encodedAvvisi = URLEncoder.encode(String.join(" | ", result.avvisi()), StandardCharsets.UTF_8)
                    .replace("+", "%20");
            response.header("X-Carrello-Avvisi", encodedAvvisi);
        }
        if (!result.idsNonDisponibili().isEmpty()) {
            String ids = result.idsNonDisponibili().stream()
                    .map(String::valueOf)
                    .collect(Collectors.joining(","));
            response.header("X-Carrello-Non-Disponibili", ids);
        }
        return response.body(xmlSerializerService.serializeCarrello(result.elementi()));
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
