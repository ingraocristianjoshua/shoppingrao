package it.shoppingrao.archivio.controller;

import it.shoppingrao.archivio.dao.ProdottoDao;
import it.shoppingrao.archivio.model.Prodotto;
import it.shoppingrao.archivio.service.ProdottoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProdottoApiServletTest {

    private ProdottoApiServlet prodottoApiServlet;
    private CategorieApiServlet categorieApiServlet;

    @BeforeEach
    void setUp() {
        InMemoryProdottoDao dao = new InMemoryProdottoDao();
        dao.store.put(1L, creaProdotto(1L, "elettronica", "Mouse Wireless", "Bluetooth", "Logitech", true));
        dao.store.put(2L, creaProdotto(2L, "elettronica", "Cuffie Studio", "Wireless ANC", "Sony", true));
        dao.store.put(3L, creaProdotto(3L, "libri", "Clean Code", "Ingegneria software", "Pearson", true));
        dao.store.put(4L, creaProdotto(4L, "abbigliamento", "Giacca Invernale", "Impermeabile", "TNF", true));
        dao.store.put(5L, creaProdotto(5L, "elettronica", "Prodotto Nascosto", "Wireless", "Test", false));

        ProdottoService service = new ProdottoService(dao);
        this.prodottoApiServlet = new ProdottoApiServlet(service);
        this.categorieApiServlet = new CategorieApiServlet(service);
    }

    @Test
    void getElencoSenzaCategoria_restituisceTutteConLimite() throws Exception {
        ResponseCapture resp = invokeProdottoApi(null, Map.of("limit", "2"));

        assertEquals(HttpServletResponse.SC_OK, resp.status);
        assertEquals("application/xml; charset=UTF-8", resp.contentType);
        assertTrue(resp.body.contains("<prodotti categoria=\"tutte\">"));
        assertEquals(2, countOccurrences(resp.body, "<prodotto>"));
        assertFalse(resp.body.contains("Prodotto Nascosto"));
    }

    @Test
    void getElencoPerCategoria_filtraERispettaLimite() throws Exception {
        ResponseCapture resp = invokeProdottoApi("/", Map.of("categoria", "elettronica", "limit", "1"));

        assertEquals(HttpServletResponse.SC_OK, resp.status);
        assertTrue(resp.body.contains("<prodotti categoria=\"elettronica\">"));
        assertEquals(1, countOccurrences(resp.body, "<prodotto>"));
    }

    @Test
    void getSingoloProdotto_gestisceAttivoDisattivoInesistenteEIdNonValido() throws Exception {
        ResponseCapture ok = invokeProdottoApi("/1", Map.of());
        assertEquals(HttpServletResponse.SC_OK, ok.status);
        assertTrue(ok.body.contains("<id>1</id>"));
        assertTrue(ok.body.contains("<categoria>elettronica</categoria>"));

        ResponseCapture disattivo = invokeProdottoApi("/5", Map.of());
        assertEquals(HttpServletResponse.SC_NOT_FOUND, disattivo.status);
        assertTrue(disattivo.body.contains("<codice>NOT_FOUND</codice>"));

        ResponseCapture inesistente = invokeProdottoApi("/999", Map.of());
        assertEquals(HttpServletResponse.SC_NOT_FOUND, inesistente.status);

        ResponseCapture nonNumerico = invokeProdottoApi("/abc", Map.of());
        assertEquals(HttpServletResponse.SC_BAD_REQUEST, nonNumerico.status);
        assertTrue(nonNumerico.body.contains("<codice>BAD_REQUEST</codice>"));
    }

    @Test
    void getRicerca_usaOrdinamentoDeterministicoEValidaParametroQ() throws Exception {
        ResponseCapture viaSubpath = invokeProdottoApi("/ricerca", Map.of("q", "wireless"));
        assertEquals(HttpServletResponse.SC_OK, viaSubpath.status);
        assertTrue(viaSubpath.body.contains("<prodotti categoria=\"tutte\">"));
        assertTrue(viaSubpath.body.indexOf("Cuffie Studio") < viaSubpath.body.indexOf("Mouse Wireless"));
        assertFalse(viaSubpath.body.contains("Prodotto Nascosto"));

        ResponseCapture viaRoot = invokeProdottoApi(null, Map.of("q", "wireless", "categoria", "elettronica", "limit", "1"));
        assertEquals(HttpServletResponse.SC_OK, viaRoot.status);
        assertTrue(viaRoot.body.contains("<prodotti categoria=\"elettronica\">"));
        assertTrue(viaRoot.body.contains("Cuffie Studio"));
        assertFalse(viaRoot.body.contains("Mouse Wireless"));

        ResponseCapture senzaQ = invokeProdottoApi("/ricerca", Map.of());
        assertEquals(HttpServletResponse.SC_BAD_REQUEST, senzaQ.status);
        assertTrue(senzaQ.body.contains("<codice>BAD_REQUEST</codice>"));
    }

    @Test
    void getCategorie_suEntrambiGliEndpoint_restituisceXmlCategorie() throws Exception {
        ResponseCapture viaProdotti = invokeProdottoApi("/categorie", Map.of());
        assertEquals(HttpServletResponse.SC_OK, viaProdotti.status);
        assertEquals("application/xml; charset=UTF-8", viaProdotti.contentType);
        assertTrue(viaProdotti.body.contains("<categorie>"));
        assertTrue(viaProdotti.body.contains("<categoria>abbigliamento</categoria>"));
        assertTrue(viaProdotti.body.contains("<categoria>elettronica</categoria>"));
        assertTrue(viaProdotti.body.contains("<categoria>libri</categoria>"));

        ResponseCapture viaCategorie = new ResponseCapture();
        categorieApiServlet.doGet(fakeRequest(null, Map.of()), viaCategorie.asProxy());
        assertEquals(HttpServletResponse.SC_OK, viaCategorie.status);
        assertEquals(viaProdotti.body, viaCategorie.body);
    }

    private ResponseCapture invokeProdottoApi(String pathInfo, Map<String, String> params) throws Exception {
        ResponseCapture capture = new ResponseCapture();
        prodottoApiServlet.doGet(fakeRequest(pathInfo, params), capture.asProxy());
        return capture;
    }

    private static HttpServletRequest fakeRequest(String pathInfo, Map<String, String> params) {
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getPathInfo" -> pathInfo;
                    case "getParameter" -> params.get((String) args[0]);
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );
    }

    private static Prodotto creaProdotto(long id, String categoria, String nome, String desc, String marca, boolean attivo) {
        Prodotto p = new Prodotto();
        p.setId(id);
        p.setCategoria(categoria);
        p.setNome(nome);
        p.setDescrizione(desc);
        p.setPrezzo(new BigDecimal("29.90"));
        p.setMarca(marca);
        p.setImmagine("immagini/smartphone.png");
        p.setDisponibilita("Disponibile");
        p.setQuantitaStock(10);
        p.setAttivo(attivo);
        return p;
    }

    private static int countOccurrences(String text, String token) {
        int count = 0;
        int idx = 0;
        while ((idx = text.indexOf(token, idx)) != -1) {
            count++;
            idx += token.length();
        }
        return count;
    }

    private static class ResponseCapture {
        int status = HttpServletResponse.SC_OK;
        String contentType;
        String encoding;
        final StringWriter writer = new StringWriter();
        String body = "";

        HttpServletResponse asProxy() {
            PrintWriter printWriter = new PrintWriter(writer);
            return (HttpServletResponse) Proxy.newProxyInstance(
                    HttpServletResponse.class.getClassLoader(),
                    new Class<?>[]{HttpServletResponse.class},
                    (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "setStatus" -> status = (int) args[0];
                            case "setContentType" -> contentType = (String) args[0];
                            case "setCharacterEncoding" -> encoding = (String) args[0];
                            case "getWriter" -> {
                                return new PrintWriter(writer) {
                                    @Override
                                    public void write(String s) {
                                        super.write(s);
                                        flush();
                                        body = writer.toString();
                                    }
                                };
                            }
                            default -> throw new UnsupportedOperationException(method.getName());
                        }
                        return null;
                    }
            );
        }
    }

    private static class InMemoryProdottoDao implements ProdottoDao {
        final Map<Long, Prodotto> store = new HashMap<>();

        @Override
        public List<Prodotto> findRandom(int limit) {
            return store.values().stream()
                    .filter(Prodotto::isAttivo)
                    .sorted(Comparator.comparingLong(Prodotto::getId))
                    .limit(limit)
                    .toList();
        }

        @Override
        public List<Prodotto> findRandomByCategoria(String categoria, int limit) {
            return store.values().stream()
                    .filter(p -> p.isAttivo() && p.getCategoria().equalsIgnoreCase(categoria))
                    .sorted(Comparator.comparingLong(Prodotto::getId))
                    .limit(limit)
                    .toList();
        }

        @Override
        public List<String> findCategorieAttive() {
            return store.values().stream()
                    .filter(Prodotto::isAttivo)
                    .map(Prodotto::getCategoria)
                    .distinct()
                    .sorted()
                    .toList();
        }

        @Override
        public List<Prodotto> searchAttivi(String query, String categoriaFilter, int limit) {
            String q = query.toLowerCase();
            return store.values().stream()
                    .filter(Prodotto::isAttivo)
                    .filter(p -> categoriaFilter == null || p.getCategoria().equalsIgnoreCase(categoriaFilter))
                    .filter(p -> p.getNome().toLowerCase().contains(q)
                            || p.getDescrizione().toLowerCase().contains(q)
                            || p.getMarca().toLowerCase().contains(q))
                    .sorted(Comparator.comparing((Prodotto p) -> p.getNome().toLowerCase())
                            .thenComparingLong(Prodotto::getId))
                    .limit(limit)
                    .toList();
        }

        @Override
        public Optional<Prodotto> findById(long id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public List<Prodotto> findAll(String categoriaFilter) {
            return List.copyOf(store.values());
        }

        @Override
        public long insert(Prodotto prodotto) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean update(Prodotto prodotto) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean deleteById(long id) {
            throw new UnsupportedOperationException();
        }
    }
}
