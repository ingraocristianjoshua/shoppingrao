package it.shoppingrao.carrello.controller;

import it.shoppingrao.carrello.dto.ProfiloAggiornamentoRequest;
import it.shoppingrao.carrello.dto.UtenteDto;
import it.shoppingrao.carrello.service.UtenteService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller REST per la consultazione e modifica del proprio profilo utente.
 */
@RestController
@RequestMapping(value = "/api/profilo", produces = MediaType.APPLICATION_JSON_VALUE)
public class ProfiloController {

    private final UtenteService utenteService;

    public ProfiloController(UtenteService utenteService) {
        this.utenteService = utenteService;
    }

    @GetMapping
    public ResponseEntity<UtenteDto> getProfilo() {
        return ResponseEntity.ok(utenteService.getProfiloCorrente());
    }

    @PutMapping
    public ResponseEntity<UtenteDto> aggiornaProfilo(@RequestBody ProfiloAggiornamentoRequest request) {
        return ResponseEntity.ok(utenteService.aggiornaProfilo(request));
    }
}
