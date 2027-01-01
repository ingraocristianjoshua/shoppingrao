package it.shoppingrao.carrello.dto;

public record ProfiloAggiornamentoRequest(
        String nomeCompleto,
        String email,
        String passwordAttuale,
        String nuovaPassword
) {
}
