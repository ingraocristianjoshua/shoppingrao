package it.shoppingrao.carrello.dto;

import java.math.BigDecimal;

/**
 * DTO immutabile per serializzare una riga di carrello o di ordine senza esporre entità JPA.
 */
public record CarrelloElementoDto(
        Long idProdotto,
        String nome,
        BigDecimal prezzoUnitario,
        Integer quantita,
        String immagine
) {
}
