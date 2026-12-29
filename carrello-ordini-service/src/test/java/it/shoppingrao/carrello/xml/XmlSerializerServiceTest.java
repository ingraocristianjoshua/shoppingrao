package it.shoppingrao.carrello.xml;

import it.shoppingrao.carrello.dto.CarrelloElementoDto;
import it.shoppingrao.carrello.dto.OrdineDettaglioDto;
import it.shoppingrao.carrello.dto.OrdineRiepilogoDto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XmlSerializerServiceTest {

    private final XmlSerializerService serializer = new XmlSerializerService();

    @Test
    void serializeCarrello_produceFormatoCompatibilePrimoRilascio() {
        CarrelloElementoDto el = new CarrelloElementoDto(
                1L, "iPhone & Mac <Test>", new BigDecimal("1489.00"), 2, "immagini/smartphone.png");

        String xml = serializer.serializeCarrello(List.of(el));

        assertTrue(xml.contains("<carrello>"));
        assertTrue(xml.contains("<idProdotto>1</idProdotto>"));
        assertTrue(xml.contains("<nome>iPhone &amp; Mac &lt;Test&gt;</nome>"));
        assertTrue(xml.contains("<prezzoUnitario>1489.00</prezzoUnitario>"));
        assertTrue(xml.contains("<quantita>2</quantita>"));
        assertTrue(xml.contains("<immagine>immagini/smartphone.png</immagine>"));
    }

    @Test
    void serializeOrdini_produceElencoSnelloSenzaRigheDettaglio() {
        OrdineRiepilogoDto riepilogo = new OrdineRiepilogoDto(
                10L, LocalDateTime.of(2026, 12, 20, 14, 0, 0), "SPEDITO", new BigDecimal("120.50"), 3);

        String xml = serializer.serializeOrdini(List.of(riepilogo));

        assertTrue(xml.contains("<ordini>"));
        assertTrue(xml.contains("<idOrdine>10</idOrdine>"));
        assertTrue(xml.contains("<numeroArticoli>3</numeroArticoli>"));
        assertFalse(xml.contains("<elementi>"));
    }

    @Test
    void serializeOrdineDettaglio_contieneElementiAnaloghiAlCarrello() {
        CarrelloElementoDto item = new CarrelloElementoDto(
                204L, "Champion Hoodie", new BigDecimal("85.00"), 1, "immagini/felpa.png");
        OrdineDettaglioDto ordine = new OrdineDettaglioDto(
                42L,
                LocalDateTime.of(2026, 12, 15, 17, 30, 0),
                "CONFERMATO",
                new BigDecimal("85.00"),
                List.of(item)
        );

        String xml = serializer.serializeOrdineDettaglio(ordine);

        assertTrue(xml.contains("<idOrdine>42</idOrdine>"));
        assertTrue(xml.contains("<totaleComplessivo>85.00</totaleComplessivo>"));
        assertTrue(xml.contains("<idProdotto>204</idProdotto>"));
        assertTrue(xml.contains("<prezzoUnitario>85.00</prezzoUnitario>"));
    }
}
