package it.shoppingrao.carrello.xml;

import it.shoppingrao.carrello.dto.CarrelloElementoDto;
import it.shoppingrao.carrello.dto.OrdineDettaglioDto;
import it.shoppingrao.carrello.dto.OrdineRiepilogoDto;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Serializzatore XML per carrello, ordini ed errori basato esclusivamente su DTO immutabili.
 * Mantiene il formato XML del carrello compatibile al 100% con il Primo Rilascio
 * e utilizza una struttura analoga per i dettagli degli ordini passati.
 */
@Service
public class XmlSerializerService {

    private static final DateTimeFormatter ISO_DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    public String serializeCarrello(List<CarrelloElementoDto> elementi) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<carrello>\n");
        for (CarrelloElementoDto el : elementi) {
            appendElementoXml(sb, "  ", el);
        }
        sb.append("</carrello>");
        return sb.toString();
    }

    /**
     * Serializza l'elenco storico ordini in formato snello (senza righe dettaglio).
     */
    public String serializeOrdini(List<OrdineRiepilogoDto> ordini) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<ordini>\n");
        for (OrdineRiepilogoDto ordine : ordini) {
            sb.append("  <ordine>\n");
            sb.append("    <idOrdine>").append(ordine.idOrdine()).append("</idOrdine>\n");
            sb.append("    <dataOrdine>").append(ordine.dataOrdine().format(ISO_DATE_FMT)).append("</dataOrdine>\n");
            sb.append("    <stato>").append(escapeXml(ordine.stato())).append("</stato>\n");
            sb.append("    <totaleComplessivo>").append(formatDecimal(ordine.totaleComplessivo())).append("</totaleComplessivo>\n");
            sb.append("    <numeroArticoli>").append(ordine.numeroArticoli()).append("</numeroArticoli>\n");
            sb.append("  </ordine>\n");
        }
        sb.append("</ordini>");
        return sb.toString();
    }

    public String serializeOrdineDettaglio(OrdineDettaglioDto ordine) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<ordine>\n");
        sb.append("  <idOrdine>").append(ordine.idOrdine()).append("</idOrdine>\n");
        sb.append("  <dataOrdine>").append(ordine.dataOrdine().format(ISO_DATE_FMT)).append("</dataOrdine>\n");
        sb.append("  <stato>").append(escapeXml(ordine.stato())).append("</stato>\n");
        sb.append("  <totaleComplessivo>").append(formatDecimal(ordine.totaleComplessivo())).append("</totaleComplessivo>\n");
        sb.append("  <elementi>\n");
        for (CarrelloElementoDto el : ordine.elementi()) {
            appendElementoXml(sb, "    ", el);
        }
        sb.append("  </elementi>\n");
        sb.append("</ordine>\n");
        return sb.toString();
    }

    public String serializeOrdineConfermato(OrdineDettaglioDto ordine) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<ordineConfermato>\n");
        sb.append("  <idOrdine>").append(ordine.idOrdine()).append("</idOrdine>\n");
        sb.append("  <dataOrdine>").append(ordine.dataOrdine().format(ISO_DATE_FMT)).append("</dataOrdine>\n");
        sb.append("  <stato>").append(escapeXml(ordine.stato())).append("</stato>\n");
        sb.append("  <totaleComplessivo>").append(formatDecimal(ordine.totaleComplessivo())).append("</totaleComplessivo>\n");
        sb.append("  <numeroArticoli>").append(ordine.elementi().size()).append("</numeroArticoli>\n");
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

    private void appendElementoXml(StringBuilder sb, String indent, CarrelloElementoDto el) {
        sb.append(indent).append("<elemento>\n");
        sb.append(indent).append("  <idProdotto>").append(el.idProdotto()).append("</idProdotto>\n");
        sb.append(indent).append("  <nome>").append(escapeXml(el.nome())).append("</nome>\n");
        sb.append(indent).append("  <prezzoUnitario>").append(formatDecimal(el.prezzoUnitario())).append("</prezzoUnitario>\n");
        sb.append(indent).append("  <quantita>").append(el.quantita()).append("</quantita>\n");
        sb.append(indent).append("  <immagine>").append(escapeXml(el.immagine())).append("</immagine>\n");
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
