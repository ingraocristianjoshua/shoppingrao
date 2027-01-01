package it.shoppingrao.carrello.client;

import java.math.BigDecimal;

public record ProdottoEsternoDto(
        Long id,
        String nome,
        BigDecimal prezzo,
        String immagine,
        String disponibilita
) {
}
