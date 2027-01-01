package it.shoppingrao.carrello.security;

import it.shoppingrao.carrello.controller.AdminController;
import it.shoppingrao.carrello.controller.CarrelloController;
import it.shoppingrao.carrello.controller.OrdiniController;
import it.shoppingrao.carrello.controller.ProfiloController;
import it.shoppingrao.carrello.dto.CarrelloElementoDto;
import it.shoppingrao.carrello.dto.OrdineDettaglioDto;
import it.shoppingrao.carrello.dto.UtenteDto;
import it.shoppingrao.carrello.exception.GlobalExceptionHandler;
import it.shoppingrao.carrello.exception.RisorsaNonTrovataException;
import it.shoppingrao.carrello.model.Utente;
import it.shoppingrao.carrello.repository.UtenteRepository;
import it.shoppingrao.carrello.service.CarrelloService;
import it.shoppingrao.carrello.service.OrdineService;
import it.shoppingrao.carrello.service.UtenteService;
import it.shoppingrao.carrello.xml.XmlSerializerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.context.support.WithSecurityContextTestExecutionListener;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import jakarta.servlet.http.Cookie;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.containsString;

@WebMvcTest(controllers = {CarrelloController.class, OrdiniController.class, ProfiloController.class, AdminController.class})
@TestExecutionListeners({
        DependencyInjectionTestExecutionListener.class,
        WithSecurityContextTestExecutionListener.class
})
@Import({
        SecurityConfig.class,
        ActiveUserFilter.class,
        GlobalExceptionHandler.class,
        XmlSerializerService.class,
        SecurityAccessTest.StubConfig.class
})
class SecurityAccessTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SessionRegistry sessionRegistry;

    @TestConfiguration
    static class StubConfig {

        private static final Map<String, Utente> TEST_USERS = new ConcurrentHashMap<>();

        static {
            TEST_USERS.put("mario", creaUtente(1L, "mario", "CUSTOMER", true));
            TEST_USERS.put("disabilitato", creaUtente(2L, "disabilitato", "CUSTOMER", false));
            TEST_USERS.put("admin", creaUtente(3L, "admin", "ADMIN", true));
        }

        private static Utente creaUtente(Long id, String username, String ruolo, boolean attivo) {
            Utente u = new Utente();
            u.setId(id);
            u.setUsername(username);
            u.setEmail(username + "@test.it");
            u.setNomeCompleto("Test " + username);
            u.setRuolo(ruolo);
            u.setAttivo(attivo);
            u.setDataCreazione(LocalDateTime.now());
            return u;
        }

        @Bean
        UtenteRepository utenteRepository() {
            return (UtenteRepository) Proxy.newProxyInstance(
                    UtenteRepository.class.getClassLoader(),
                    new Class<?>[]{UtenteRepository.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "findByUsername" -> Optional.ofNullable(TEST_USERS.get(args[0]));
                        case "findByUsernameIgnoreCase" -> TEST_USERS.values().stream()
                                .filter(u -> u.getUsername().equalsIgnoreCase((String) args[0]))
                                .findFirst();
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        case "toString" -> "UtenteRepositoryStub";
                        default -> throw new UnsupportedOperationException(method.getName());
                    }
            );
        }

        @Bean
        UtenteService utenteService(UtenteRepository utenteRepository) {
            return new UtenteService(utenteRepository, null, null, null, null) {
                @Override
                public UtenteDto getProfiloCorrente() {
                    return new UtenteDto(1L, "mario", "mario@test.it", "Test mario", "CUSTOMER", true, LocalDateTime.now());
                }

                @Override
                public List<UtenteDto> getUtentiOrdinari() {
                    return List.of();
                }
            };
        }

        @Bean
        CarrelloService carrelloService() {
            return new CarrelloService(null, null, null) {
                @Override
                public List<CarrelloElementoDto> getElementiCarrello() {
                    return List.of();
                }

                @Override
                public List<CarrelloElementoDto> svuotaCarrello() {
                    return List.of();
                }
            };
        }

        @Bean
        OrdineService ordineService() {
            return new OrdineService(null, null, null, null) {
                @Override
                public OrdineDettaglioDto getDettaglioOrdine(Long idOrdine) {
                    throw new RisorsaNonTrovataException("Ordine #" + idOrdine + " non trovato.");
                }
            };
        }
    }

    @Test
    void visitatoreNonAutenticato_riceve401SuApiCarrello() throws Exception {
        mockMvc.perform(get("/api/carrello"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void visitatoreNonAutenticato_vieneReindirizzatoALoginSuPaginaRiservata() throws Exception {
        mockMvc.perform(get("/carrello.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html"));
    }

    @Test
    @WithMockUser(username = "mario", roles = "CUSTOMER")
    void utenteOrdinario_nonPuoAccedereAreaAdmin() throws Exception {
        mockMvc.perform(get("/api/admin/utenti"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "mario", roles = "CUSTOMER")
    void utenteOrdinario_puoAccedereAlProprioProfiloECarrello() throws Exception {
        mockMvc.perform(get("/api/profilo"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/carrello?sync=false"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "disabilitato", roles = "CUSTOMER")
    void utenteDisabilitato_vieneBloccatoImmediatamente() throws Exception {
        mockMvc.perform(get("/api/carrello?sync=false"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void amministratore_accedeAreaAdmin() throws Exception {
        mockMvc.perform(get("/api/admin/utenti"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "mario", roles = "CUSTOMER")
    void utenteOrdinario_riceve403HtmlSuPaginaAdmin() throws Exception {
        mockMvc.perform(get("/admin.html"))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString("Accesso negato (403)")));
    }

    @Test
    @WithMockUser(username = "mario", roles = "CUSTOMER")
    void utenteOrdinario_nonAccedeOrdineAltrui() throws Exception {
        mockMvc.perform(get("/api/ordini/999"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("<errore>")));
    }

    @Test
    @WithMockUser(username = "mario", roles = "CUSTOMER")
    void endpointApiInesistente_restituisce404ENon500() throws Exception {
        mockMvc.perform(get("/api/profilo/altro"))
                .andExpect(status().isNotFound());
    }

    @Test
    void sessioneChiusaDallAdmin_riceve401SuApi() throws Exception {
        mockMvc.perform(get("/api/carrello").session(sessioneScaduta()))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(containsString("Account disabilitato")));
    }

    @Test
    void sessioneChiusaDallAdmin_vieneReindirizzataAlLoginSullePagine() throws Exception {
        mockMvc.perform(get("/carrello.html").session(sessioneScaduta()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html?error=disabled"));
    }

    @Test
    void primaPagina_consegnaIlCookieCsrfLeggibileDaJavaScript() throws Exception {
        mockMvc.perform(get("/login.html"))
                .andExpect(cookie().exists("XSRF-TOKEN"))
                .andExpect(cookie().httpOnly("XSRF-TOKEN", false));
    }

    @Test
    @WithMockUser(username = "mario", roles = "CUSTOMER")
    void modificaSenzaTokenCsrf_riceve403() throws Exception {
        mockMvc.perform(delete("/api/carrello"))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString("Token di sicurezza")));
    }

    @Test
    @WithMockUser(username = "mario", roles = "CUSTOMER")
    void modificaConTokenCsrfErrato_riceve403() throws Exception {
        mockMvc.perform(delete("/api/carrello")
                        .cookie(new Cookie("XSRF-TOKEN", "token-vero"))
                        .header("X-XSRF-TOKEN", "token-falso"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "mario", roles = "CUSTOMER")
    void modificaConTokenCsrfDelCookie_vieneAccettata() throws Exception {
        MvcResult pagina = mockMvc.perform(get("/login.html")).andReturn();
        Cookie token = pagina.getResponse().getCookie("XSRF-TOKEN");

        mockMvc.perform(delete("/api/carrello")
                        .cookie(token)
                        .header("X-XSRF-TOKEN", token.getValue()))
                .andExpect(status().is2xxSuccessful());
    }

    private MockHttpSession sessioneScaduta() {
        MockHttpSession session = new MockHttpSession();
        sessionRegistry.registerNewSession(session.getId(), "mario");
        sessionRegistry.getSessionInformation(session.getId()).expireNow();
        return session;
    }
}
