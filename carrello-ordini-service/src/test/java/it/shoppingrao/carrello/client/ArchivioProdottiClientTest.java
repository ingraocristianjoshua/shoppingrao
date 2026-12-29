package it.shoppingrao.carrello.client;

import it.shoppingrao.carrello.exception.RichiestaNonValidaException;
import it.shoppingrao.carrello.exception.RisorsaNonTrovataException;
import it.shoppingrao.carrello.exception.ServizioEsternoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.DefaultUriBuilderFactory;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ArchivioProdottiClientTest {

    private MockRestServiceServer mockServer;
    private ArchivioProdottiClient client;

    @BeforeEach
    void setUp() {
        RestTemplate restTemplate = new RestTemplate();
        restTemplate.setUriTemplateHandler(new DefaultUriBuilderFactory("http://localhost:8081/archivio-prodotti"));
        mockServer = MockRestServiceServer.createServer(restTemplate);
        client = new ArchivioProdottiClient(restTemplate);
    }

    @Test
    void getProdottoById_parsingXmlValido() {
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <prodotto>
                  <id>1</id>
                  <categoria>elettronica</categoria>
                  <nome>iPhone 16 Pro Max</nome>
                  <descrizione>Display OLED</descrizione>
                  <prezzo>1489.00</prezzo>
                  <marca>Apple</marca>
                  <immagine>immagini/smartphone.png</immagine>
                  <disponibilita>Disponibile</disponibilita>
                </prodotto>
                """;
        mockServer.expect(requestTo("http://localhost:8081/archivio-prodotti/api/prodotti/1"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(xml, MediaType.APPLICATION_XML));

        ProdottoEsternoDto dto = client.getProdottoById(1L);

        assertEquals(1L, dto.id());
        assertEquals("iPhone 16 Pro Max", dto.nome());
        assertEquals(new BigDecimal("1489.00"), dto.prezzo());
        assertEquals("Disponibile", dto.disponibilita());
        mockServer.verify();
    }

    @Test
    void getProdottoById_errore400_mappaARichiestaNonValida() {
        mockServer.expect(requestTo("http://localhost:8081/archivio-prodotti/api/prodotti/-1"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST));

        assertThrows(RichiestaNonValidaException.class, () -> client.getProdottoById(-1L));
        mockServer.verify();
    }

    @Test
    void getProdottoById_errore404_mappaARisorsaNonTrovata() {
        mockServer.expect(requestTo("http://localhost:8081/archivio-prodotti/api/prodotti/999"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThrows(RisorsaNonTrovataException.class, () -> client.getProdottoById(999L));
        mockServer.verify();
    }

    @Test
    void getProdottoById_xmlPrivoDiCampiObbligatori_lanciaServizioEsterno() {
        String xmlIncompleto = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><prodotto><id>1</id></prodotto>";
        mockServer.expect(requestTo("http://localhost:8081/archivio-prodotti/api/prodotti/1"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(xmlIncompleto, MediaType.APPLICATION_XML));

        assertThrows(ServizioEsternoException.class, () -> client.getProdottoById(1L));
        mockServer.verify();
    }

    @Test
    void getProdottoById_xmlConDoctype_bloccatoPerSicurezzaXxe() {
        String xmlMalevolo = """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE foo [ <!ENTITY xxe SYSTEM "file:///etc/passwd"> ]>
                <prodotto><id>1</id><nome>&xxe;</nome><prezzo>10.00</prezzo></prodotto>
                """;
        mockServer.expect(requestTo("http://localhost:8081/archivio-prodotti/api/prodotti/1"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(xmlMalevolo, MediaType.APPLICATION_XML));

        assertThrows(ServizioEsternoException.class, () -> client.getProdottoById(1L));
        mockServer.verify();
    }
}
