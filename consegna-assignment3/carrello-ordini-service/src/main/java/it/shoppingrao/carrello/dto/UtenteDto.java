package it.shoppingrao.carrello.dto;

import it.shoppingrao.carrello.model.Utente;

import java.time.LocalDateTime;

public record UtenteDto(
        Long id,
        String username,
        String email,
        String nomeCompleto,
        String ruolo,
        boolean attivo,
        LocalDateTime dataCreazione
) {
    public static UtenteDto fromEntity(Utente utente) {
        return new UtenteDto(
                utente.getId(),
                utente.getUsername(),
                utente.getEmail(),
                utente.getNomeCompleto(),
                utente.getRuolo(),
                utente.isAttivo(),
                utente.getDataCreazione()
        );
    }
}
