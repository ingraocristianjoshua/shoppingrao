package it.shoppingrao.carrello.client;

import it.shoppingrao.carrello.exception.RichiestaNonValidaException;
import it.shoppingrao.carrello.exception.RisorsaNonTrovataException;
import it.shoppingrao.carrello.exception.ServizioEsternoException;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.math.BigDecimal;

/**
 * Client HTTP per comunicare esclusivamente tramite API XML con il Servizio 2 (archivio-prodotti-service).
 * Non accede mai direttamente al database dell'altro servizio.
 */
@Component
public class ArchivioProdottiClient implements CatalogoProdottiPort {

    private final RestTemplate restTemplate;

    public ArchivioProdottiClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Esegue una chiamata HTTP GET verso /api/prodotti/{id} del Servizio 2 (porta 8081)
     * e converte la risposta XML in un DTO. Traduce gli errori HTTP/rete in eccezioni di dominio.
     */
    @Override
    public ProdottoEsternoDto getProdottoById(long idProdotto) {
        try {
            ResponseEntity<String> response = restTemplate.getForEntity("/api/prodotti/{id}", String.class, idProdotto);
            String xmlBody = response.getBody();
            if (xmlBody == null || xmlBody.isBlank()) {
                throw new ServizioEsternoException("Risposta XML vuota dal servizio archivio prodotti.");
            }
            return parseProdottoXml(xmlBody);
        } catch (HttpClientErrorException.NotFound e) {
            throw new RisorsaNonTrovataException("Prodotto #" + idProdotto + " non trovato nell'archivio prodotti.");
        } catch (HttpClientErrorException.BadRequest e) {
            throw new RichiestaNonValidaException("ID prodotto #" + idProdotto + " non valido per l'archivio prodotti.");
        } catch (RestClientException e) {
            throw new ServizioEsternoException(
                    "Servizio Archivio Prodotti temporaneamente non raggiungibile. Riprova tra poco.", e);
        }
    }

    private ProdottoEsternoDto parseProdottoXml(String xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            // Hardening XML completo contro XXE e inclusione di entità esterne
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);

            Document doc = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
            Element root = doc.getDocumentElement();

            String idRaw = getTagText(root, "id");
            String nome = getTagText(root, "nome");
            String prezzoRaw = getTagText(root, "prezzo");
            if (idRaw.isBlank() || nome.isBlank() || prezzoRaw.isBlank()) {
                throw new ServizioEsternoException("Risposta XML dell'archivio prodotti priva di campi obbligatori.");
            }

            long id = Long.parseLong(idRaw);
            BigDecimal prezzo = new BigDecimal(prezzoRaw);
            if (id <= 0 || prezzo.compareTo(BigDecimal.ZERO) < 0) {
                throw new ServizioEsternoException("Risposta XML dell'archivio prodotti con valori non validi.");
            }

            String immagine = getTagText(root, "immagine");
            String disponibilita = getTagText(root, "disponibilita");

            return new ProdottoEsternoDto(id, nome, prezzo, immagine, disponibilita);
        } catch (ServizioEsternoException e) {
            throw e;
        } catch (Exception e) {
            throw new ServizioEsternoException("Errore durante il parsing della risposta XML dell'archivio prodotti.", e);
        }
    }

    private String getTagText(Element parent, String tagName) {
        NodeList list = parent.getElementsByTagName(tagName);
        if (list.getLength() == 0) {
            return "";
        }
        return list.item(0).getTextContent().trim();
    }
}
