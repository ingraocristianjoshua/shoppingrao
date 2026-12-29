package it.shoppingrao.carrello.xml;

import it.shoppingrao.carrello.model.CarrelloElemento;
import it.shoppingrao.carrello.model.Ordine;
import it.shoppingrao.carrello.model.OrdineElemento;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Serializzatore XML per carrello, ordini ed errori.
 * Mantiene il formato XML del carrello compatibile al 100% con il Primo Rilascio
 * e usa una struttura analoga per i dettagli degli ordini passati.
 */
@Service
public class XmlSerializerService {

    private static final DateTimeFormatter ISO_DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    public String serializeCarrello(List<CarrelloElemento> elementi) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<carrello>\n");
        for (CarrelloElemento el : elementi) {
            appendElementoXml(sb, "  ", el.getIdProdotto(), el.getNome(),
                    el.getPrezzoUnitario(), el.getQuantita(), el.getImmagine());
        }
        sb.append("</carrello>");
        return sb.toString();
    }

    public String serializeOrdini(List<Ordine> ordini) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<ordini>\n");
        for (Ordine ordine : ordini) {
            appendOrdineXml(sb, ordine, "  ");
        }
        sb.append("</ordini>");
        return sb.toString();
    }

    public String serializeOrdineDettaglio(Ordine ordine) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        appendOrdineXml(sb, ordine, "");
        return sb.toString();
    }

    public String serializeOrdineConfermato(Ordine ordine) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<ordineConfermato>\n");
        sb.append("  <idOrdine>").append(ordine.getId()).append("</idOrdine>\n");
        sb.append("  <dataOrdine>").append(ordine.getDataOrdine().format(ISO_DATE_FMT)).append("</dataOrdine>\n");
        sb.append("  <stato>").append(escapeXml(ordine.getStato())).append("</stato>\n");
        sb.append("  <totaleComplessivo>").append(formatDecimal(ordine.getTotaleComplessivo())).append("</totaleComplessivo>\n");
        sb.append("  <numeroArticoli>").append(ordine.getElementi().size()).append("</numeroArticoli>\n");
        sb.append("</ordineConfermato>");
        return sb.toString();
    }

    public String serializeErrore(String codice, String messaggio) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<errore>\n");
        sb.append("  <codice>").append(escapeXml(codice)).append("</codice>\n");
        sb.append("  <messaggio>").append(escapeXml(messaggio)).append("</messaggio>\n");
        sb.append("</errore>");
        return sb.toString();
    }

    private void appendOrdineXml(StringBuilder sb, Ordine ordine, String indent) {
        sb.append(indent).append("<ordine>\n");
        sb.append(indent).append("  <idOrdine>").append(ordine.getId()).append("</idOrdine>\n");
        sb.append(indent).append("  <dataOrdine>").append(ordine.getDataOrdine().format(ISO_DATE_FMT)).append("</dataOrdine>\n");
        sb.append(indent).append("  <stato>").append(escapeXml(ordine.getStato())).append("</stato>\n");
        sb.append(indent).append("  <totaleComplessivo>").append(formatDecimal(ordine.getTotaleComplessivo())).append("</totaleComplessivo>\n");
        sb.append(indent).append("  <elementi>\n");
        for (OrdineElemento el : ordine.getElementi()) {
            appendElementoXml(sb, indent + "    ", el.getIdProdotto(), el.getNome(),
                    el.getPrezzoUnitario(), el.getQuantita(), el.getImmagine());
        }
        sb.append(indent).append("  </elementi>\n");
        sb.append(indent).append("</ordine>\n");
    }

    private void appendElementoXml(StringBuilder sb, String indent, Long idProdotto, String nome,
                                   BigDecimal prezzoUnitario, Integer quantita, String immagine) {
        sb.append(indent).append("<elemento>\n");
        sb.append(indent).append("  <idProdotto>").append(idProdotto).append("</idProdotto>\n");
        sb.append(indent).append("  <nome>").append(escapeXml(nome)).append("</nome>\n");
        sb.append(indent).append("  <prezzoUnitario>").append(formatDecimal(prezzoUnitario)).append("</prezzoUnitario>\n");
        sb.append(indent).append("  <quantita>").append(quantita).append("</quantita>\n");
        sb.append(indent).append("  <immagine>").append(escapeXml(immagine)).append("</immagine>\n");
        sb.append(indent).append("</elemento>\n");
    }

    private String formatDecimal(BigDecimal value) {
        if (value == null) {
            return "0.00";
        }
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String escapeXml(String input) {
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
