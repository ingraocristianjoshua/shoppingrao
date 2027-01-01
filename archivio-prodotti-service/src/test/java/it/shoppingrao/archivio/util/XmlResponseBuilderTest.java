package it.shoppingrao.archivio.util;

import it.shoppingrao.archivio.model.Prodotto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XmlResponseBuilderTest {

    @Test
    void buildProdottiCategoriaXml_esportaSoloCampiXmlPrevisti() {
        Prodotto p = new Prodotto();
        p.setId(1L);
        p.setCategoria("elettronica");
        p.setNome("iPhone 16 & Pro");
        p.setDescrizione("Display OLED");
        p.setPrezzo(new BigDecimal("1489.0"));
        p.setMarca("Apple");
        p.setImmagine("immagini/smartphone.png");
        p.setDisponibilita("Disponibile");
        // Campi interni che NON devono essere esportati nell'XML
        p.setSku("INTERNAL-SKU-01");
        p.setQuantitaStock(99);
        p.setNoteInterne("Nota riservata");

        String xml = XmlResponseBuilder.buildProdottiCategoriaXml("elettronica", List.of(p));

        assertTrue(xml.contains("<prodotti categoria=\"elettronica\">"));
        assertTrue(xml.contains("<nome>iPhone 16 &amp; Pro</nome>"));
        assertTrue(xml.contains("<prezzo>1489.00</prezzo>"));
        assertFalse(xml.contains("INTERNAL-SKU-01"));
        assertFalse(xml.contains("Nota riservata"));
    }

    @Test
    void buildProdottiCategoriaXml_listaVuota_produceRadiceValida() {
        String xml = XmlResponseBuilder.buildProdottiCategoriaXml("libri", List.of());

        assertTrue(xml.contains("<prodotti categoria=\"libri\">"));
        assertTrue(xml.contains("</prodotti>"));
        assertFalse(xml.contains("<prodotto>"));
    }

    @Test
    void buildSingoloProdottoXml_includeCategoriaMaEscludeCampiInterni() {
        Prodotto p = new Prodotto();
        p.setId(5L);
        p.setCategoria("abbigliamento");
        p.setNome("Giacca 'Retro'");
        p.setDescrizione("Impermeabile");
        p.setPrezzo(new BigDecimal("199.9"));
        p.setMarca("TNF");
        p.setImmagine("immagini/giacca.png");
        p.setDisponibilita("Disponibile");
        p.setSku("SECRET-SKU");
        p.setNoteInterne("Nota privata");

        String xml = XmlResponseBuilder.buildSingoloProdottoXml(p);

        assertTrue(xml.contains("<categoria>abbigliamento</categoria>"));
        assertTrue(xml.contains("<nome>Giacca &apos;Retro&apos;</nome>"));
        assertTrue(xml.contains("<prezzo>199.90</prezzo>"));
        assertFalse(xml.contains("SECRET-SKU"));
        assertFalse(xml.contains("Nota privata"));
    }

    @Test
    void buildCategorieXml_gestiscePopolataVuotaEEscaping() {
        String xml = XmlResponseBuilder.buildCategorieXml(List.of("abbigliamento", "casa & giardino"));
        assertTrue(xml.contains("<categorie>"));
        assertTrue(xml.contains("<categoria>abbigliamento</categoria>"));
        assertTrue(xml.contains("<categoria>casa &amp; giardino</categoria>"));
        assertTrue(xml.contains("</categorie>"));

        String emptyXml = XmlResponseBuilder.buildCategorieXml(List.of());
        assertTrue(emptyXml.contains("<categorie>"));
        assertTrue(emptyXml.contains("</categorie>"));
        assertFalse(emptyXml.contains("<categoria>"));
    }
}
