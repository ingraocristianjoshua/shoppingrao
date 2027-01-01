package it.shoppingrao.carrello.dto;

import java.util.List;

/**
 * Risultato della lettura del carrello con eventuale riallineamento verso il Servizio 2.
 * Mantiene separati gli articoli (serializzati secondo carrello.xsd) dagli avvisi operativi.
 */
public record CarrelloSyncResult(
        List<CarrelloElementoDto> elementi,
        List<String> avvisi,
        List<Long> idsNonDisponibili
) {
}
