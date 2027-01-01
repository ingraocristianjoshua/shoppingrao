package it.shoppingrao.carrello.controller;

import it.shoppingrao.carrello.dto.UtenteDto;
import it.shoppingrao.carrello.service.UtenteService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Controller REST riservato all'amministratore per la gestione degli account ordinari.
 */
@RestController
@RequestMapping(value = "/api/admin/utenti", produces = MediaType.APPLICATION_JSON_VALUE)
public class AdminController {

    private final UtenteService utenteService;

    public AdminController(UtenteService utenteService) {
        this.utenteService = utenteService;
    }

    @GetMapping
    public ResponseEntity<List<UtenteDto>> listaUtenti() {
        return ResponseEntity.ok(utenteService.getUtentiOrdinari());
    }

    @PatchMapping("/{id}/disabilita")
    public ResponseEntity<UtenteDto> disabilitaUtente(@PathVariable Long id) {
        return ResponseEntity.ok(utenteService.impostaStatoUtente(id, false));
    }

    @PatchMapping("/{id}/abilita")
    public ResponseEntity<UtenteDto> abilitaUtente(@PathVariable Long id) {
        return ResponseEntity.ok(utenteService.impostaStatoUtente(id, true));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> eliminaUtente(@PathVariable Long id) {
        utenteService.eliminaUtente(id);
        return ResponseEntity.ok(Map.of("messaggio", "Account eliminato con successo."));
    }
}
