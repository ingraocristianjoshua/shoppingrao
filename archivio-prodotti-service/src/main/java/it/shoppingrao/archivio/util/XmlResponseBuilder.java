package it.shoppingrao.archivio.util;

import it.shoppingrao.archivio.model.Prodotto;

import java.math.RoundingMode;
import java.util.List;

/**
 * Costruttore delle risposte XML conformi allo schema prodotti.xsd del Primo Rilascio.
 * Esporta solo i campi previsti dal contratto XML, escludendo i campi interni (sku, stock, note).
 */
public final class XmlResponseBuilder {

    private XmlResponseBuilder() {
    }

    public static String buildProdottiCategoriaXml(String categoria, List<Prodotto> prodotti) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<prodotti categoria=\"").append(escapeXml(categoria)).append("\">\n");
        for (Prodotto p : prodotti) {
            appendProdottoElement(sb, p, "  ", false);
        }
        sb.append("</prodotti>");
        return sb.toString();
    }

    public static String buildSingoloProdottoXml(Prodotto prodotto) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        appendProdottoElement(sb, prodotto, "", true);
        return sb.toString();
    }

    public static String buildCategorieXml(List<String> categorie) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<categorie>\n");
        for (String categoria : categorie) {
            sb.append("  <categoria>").append(escapeXml(categoria)).append("</categoria>\n");
        }
        sb.append("</categorie>");
        return sb.toString();
    }

    public static String buildErroreXml(String codice, String messaggio) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<errore>\n");
        sb.append("  <codice>").append(escapeXml(codice)).append("</codice>\n");
        sb.append("  <messaggio>").append(escapeXml(messaggio)).append("</messaggio>\n");
        sb.append("</errore>");
        return sb.toString();
    }

    private static void appendProdottoElement(StringBuilder sb, Prodotto p, String indent, boolean includeCategoria) {
        sb.append(indent).append("<prodotto>\n");
        sb.append(indent).append("  <id>").append(p.getId()).append("</id>\n");
        if (includeCategoria) {
            sb.append(indent).append("  <categoria>").append(escapeXml(p.getCategoria())).append("</categoria>\n");
        }
        sb.append(indent).append("  <nome>").append(escapeXml(p.getNome())).append("</nome>\n");
        sb.append(indent).append("  <descrizione>").append(escapeXml(p.getDescrizione())).append("</descrizione>\n");
        sb.append(indent).append("  <prezzo>")
          .append(p.getPrezzo().setScale(2, RoundingMode.HALF_UP).toPlainString())
          .append("</prezzo>\n");
        sb.append(indent).append("  <marca>").append(escapeXml(p.getMarca())).append("</marca>\n");
        sb.append(indent).append("  <immagine>").append(escapeXml(p.getImmagine())).append("</immagine>\n");
        sb.append(indent).append("  <disponibilita>").append(escapeXml(p.getDisponibilita())).append("</disponibilita>\n");
        sb.append(indent).append("</prodotto>\n");
    }

    public static String escapeXml(String input) {
        if (input == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\'' -> out.append("&apos;");
                default -> out.append(c);
            }
        }
        return out.toString();
    }
}
