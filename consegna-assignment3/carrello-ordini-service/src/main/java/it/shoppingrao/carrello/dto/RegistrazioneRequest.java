package it.shoppingrao.carrello.dto;

public record RegistrazioneRequest(
        String username,
        String email,
        String password,
        String nomeCompleto
) {
}
