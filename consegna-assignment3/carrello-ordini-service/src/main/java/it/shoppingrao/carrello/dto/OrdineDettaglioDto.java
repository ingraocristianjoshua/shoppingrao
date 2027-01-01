package it.shoppingrao.carrello.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO completo per il dettaglio di un singolo ordine (GET /api/ordini/{id} e checkout).
 */
public record OrdineDettaglioDto(
        Long idOrdine,
        LocalDateTime dataOrdine,
        String stato,
        BigDecimal totaleComplessivo,
        List<CarrelloElementoDto> elementi
) {
}
