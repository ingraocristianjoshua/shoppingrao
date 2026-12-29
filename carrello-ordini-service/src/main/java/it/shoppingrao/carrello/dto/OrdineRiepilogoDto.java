package it.shoppingrao.carrello.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO snello per l'elenco storico ordini (GET /api/ordini):
 * evita di trasferire le righe prodotto finché l'utente non richiede il dettaglio.
 */
public record OrdineRiepilogoDto(
        Long idOrdine,
        LocalDateTime dataOrdine,
        String stato,
        BigDecimal totaleComplessivo,
        long numeroArticoli
) {
}
