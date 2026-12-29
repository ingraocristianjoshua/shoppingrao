package it.shoppingrao.carrello.xml;

import it.shoppingrao.carrello.model.CarrelloElemento;
import it.shoppingrao.carrello.model.Ordine;
import it.shoppingrao.carrello.model.OrdineElemento;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class XmlSerializerServiceTest {

    private final XmlSerializerService serializer = new XmlSerializerService();

    @Test
    void serializeCarrello_produceFormatoCompatibilePrimoRilascio() {
        CarrelloElemento el = new CarrelloElemento();
        el.setIdProdotto(1L);
        el.setNome("iPhone & Mac <Test>");
        el.setPrezzoUnitario(new BigDecimal("1489.00"));
        el.setQuantita(2);
        el.setImmagine("immagini/smartphone.png");

        String xml = serializer.serializeCarrello(List.of(el));

        assertTrue(xml.contains("<carrello>"));
        assertTrue(xml.contains("<idProdotto>1</idProdotto>"));
        assertTrue(xml.contains("<nome>iPhone &amp; Mac &lt;Test&gt;</nome>"));
        assertTrue(xml.contains("<prezzoUnitario>1489.00</prezzoUnitario>"));
        assertTrue(xml.contains("<quantita>2</quantita>"));
        assertTrue(xml.contains("<immagine>immagini/smartphone.png</immagine>"));
    }

    @Test
    void serializeOrdineDettaglio_contieneElementiAnaloghiAlCarrello() {
        Ordine ordine = new Ordine();
        ordine.setId(42L);
        ordine.setDataOrdine(LocalDateTime.of(2026, 12, 15, 17, 30, 0));
        ordine.setStato("CONFERMATO");
        ordine.setTotaleComplessivo(new BigDecimal("85.00"));

        OrdineElemento item = new OrdineElemento();
        item.setIdProdotto(204L);
        item.setNome("Champion Hoodie");
        item.setPrezzoUnitario(new BigDecimal("85.00"));
        item.setQuantita(1);
        item.setImmagine("immagini/felpa.png");
        ordine.aggiungiElemento(item);

        String xml = serializer.serializeOrdineDettaglio(ordine);

        assertTrue(xml.contains("<idOrdine>42</idOrdine>"));
        assertTrue(xml.contains("<totaleComplessivo>85.00</totaleComplessivo>"));
        assertTrue(xml.contains("<idProdotto>204</idProdotto>"));
        assertTrue(xml.contains("<prezzoUnitario>85.00</prezzoUnitario>"));
    }
}
