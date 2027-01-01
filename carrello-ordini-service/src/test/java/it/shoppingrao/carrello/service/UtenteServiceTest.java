package it.shoppingrao.carrello.service;

import it.shoppingrao.carrello.dto.ProfiloAggiornamentoRequest;
import it.shoppingrao.carrello.dto.RegistrazioneRequest;
import it.shoppingrao.carrello.dto.UtenteDto;
import it.shoppingrao.carrello.exception.ConflittoRisorsaException;
import it.shoppingrao.carrello.exception.RichiestaNonValidaException;
import it.shoppingrao.carrello.model.Ordine;
import it.shoppingrao.carrello.model.Utente;
import it.shoppingrao.carrello.repository.CarrelloElementoRepository;
import it.shoppingrao.carrello.repository.OrdineRepository;
import it.shoppingrao.carrello.repository.UtenteRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UtenteServiceTest {

    private Map<Long, Utente> utentiStore;
    private AtomicLong idSeq;
    private AtomicBoolean carrelloEliminato;
    private AtomicBoolean ordiniEliminati;
    private PasswordEncoder passwordEncoder;
    private UtenteService utenteService;

    @BeforeEach
    void setUp() {
        utentiStore = new HashMap<>();
        idSeq = new AtomicLong(1);
        carrelloEliminato = new AtomicBoolean(false);
        ordiniEliminati = new AtomicBoolean(false);
        passwordEncoder = new BCryptPasswordEncoder();

        UtenteRepository utenteRepo = (UtenteRepository) Proxy.newProxyInstance(
                UtenteRepository.class.getClassLoader(),
                new Class<?>[]{UtenteRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "findById" -> Optional.ofNullable(utentiStore.get((Long) args[0]));
                    case "findByUsername" -> utentiStore.values().stream()
                            .filter(u -> u.getUsername().equals(args[0]))
                            .findFirst();
                    case "findByUsernameIgnoreCase" -> utentiStore.values().stream()
                            .filter(u -> u.getUsername().equalsIgnoreCase((String) args[0]))
                            .findFirst();
                    case "existsByUsernameIgnoreCase" -> utentiStore.values().stream()
                            .anyMatch(u -> u.getUsername().equalsIgnoreCase((String) args[0]));
                    case "existsByEmailIgnoreCase" -> utentiStore.values().stream()
                            .anyMatch(u -> u.getEmail().equalsIgnoreCase((String) args[0]));
                    case "existsByEmailIgnoreCaseAndIdNot" -> utentiStore.values().stream()
                            .anyMatch(u -> u.getEmail().equalsIgnoreCase((String) args[0])
                                    && !u.getId().equals(args[1]));
                    case "findByRuoloOrderByDataCreazioneDesc" -> utentiStore.values().stream()
                            .filter(u -> u.getRuolo().equals(args[0]))
                            .toList();
                    case "save" -> {
                        Utente u = (Utente) args[0];
                        if (u.getId() == null) {
                            u.setId(idSeq.getAndIncrement());
                        }
                        utentiStore.put(u.getId(), u);
                        yield u;
                    }
                    case "delete" -> {
                        Utente u = (Utente) args[0];
                        utentiStore.remove(u.getId());
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );

        CarrelloElementoRepository carrelloRepo = (CarrelloElementoRepository) Proxy.newProxyInstance(
                CarrelloElementoRepository.class.getClassLoader(),
                new Class<?>[]{CarrelloElementoRepository.class},
                (proxy, method, args) -> {
                    if ("deleteByUtenteId".equals(method.getName())) {
                        carrelloEliminato.set(true);
                        return null;
                    }
                    throw new UnsupportedOperationException(method.getName());
                }
        );

        OrdineRepository ordineRepo = (OrdineRepository) Proxy.newProxyInstance(
                OrdineRepository.class.getClassLoader(),
                new Class<?>[]{OrdineRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "findByUtenteId" -> List.of(new Ordine());
                    case "deleteAll" -> {
                        ordiniEliminati.set(true);
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );

        utenteService = new UtenteService(
                utenteRepo,
                carrelloRepo,
                ordineRepo,
                passwordEncoder,
                new SessionRegistryImpl()
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void registraUtente_creaAccountCustomerConPasswordHashata() {
        UtenteDto dto = utenteService.registraUtente(
                new RegistrazioneRequest("mario", "mario@test.it", "segreta123", "Mario Rossi")
        );

        Utente salvato = utentiStore.get(dto.id());
        assertEquals(UtenteService.RUOLO_CUSTOMER, salvato.getRuolo());
        assertTrue(salvato.isAttivo());
        assertNotEquals("segreta123", salvato.getPasswordHash());
        assertTrue(passwordEncoder.matches("segreta123", salvato.getPasswordHash()));
    }

    @Test
    void registraUtente_rifiutaUsernameDuplicato() {
        utenteService.registraUtente(
                new RegistrazioneRequest("mario", "mario@test.it", "segreta123", "Mario Rossi")
        );

        assertThrows(ConflittoRisorsaException.class, () ->
                utenteService.registraUtente(
                        new RegistrazioneRequest("mario", "altro@test.it", "segreta123", "Altro")
                )
        );
    }

    @Test
    void registraUtente_rifiutaPasswordCorta() {
        assertThrows(RichiestaNonValidaException.class, () ->
                utenteService.registraUtente(
                        new RegistrazioneRequest("mario", "mario@test.it", "123", "Mario Rossi")
                )
        );
    }

    @Test
    void registraUtente_accettaPasswordDi72ByteERifiutaQuelleOltre() {
        utenteService.registraUtente(
                new RegistrazioneRequest("mario", "mario@test.it", "a".repeat(72), "Mario Rossi")
        );

        assertThrows(RichiestaNonValidaException.class, () ->
                utenteService.registraUtente(
                        new RegistrazioneRequest("luigi", "luigi@test.it", "a".repeat(73), "Luigi Verdi")
                )
        );
        // 40 caratteri accentati = 80 byte in UTF-8
        assertThrows(RichiestaNonValidaException.class, () ->
                utenteService.registraUtente(
                        new RegistrazioneRequest("luigi", "luigi@test.it", "è".repeat(40), "Luigi Verdi")
                )
        );
    }

    @Test
    void registraUtente_rifiutaPasswordSoloSpazi() {
        assertThrows(RichiestaNonValidaException.class, () ->
                utenteService.registraUtente(
                        new RegistrazioneRequest("mario", "mario@test.it", "      ", "Mario Rossi")
                )
        );
    }

    @Test
    void aggiornaProfilo_rifiutaNuovaPasswordSoloSpazi() {
        utenteService.registraUtente(
                new RegistrazioneRequest("mario", "mario@test.it", "vecchia123", "Mario Rossi")
        );
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("mario", "n/a", List.of())
        );

        assertThrows(RichiestaNonValidaException.class, () ->
                utenteService.aggiornaProfilo(
                        new ProfiloAggiornamentoRequest("Mario Rossi", "mario@test.it", "vecchia123", "      ")
                )
        );
    }

    @Test
    void aggiornaProfilo_aggiornaDatiEPassword() {
        UtenteDto creato = utenteService.registraUtente(
                new RegistrazioneRequest("mario", "mario@test.it", "vecchia123", "Mario Rossi")
        );
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("mario", "n/a", List.of())
        );

        UtenteDto aggiornato = utenteService.aggiornaProfilo(
                new ProfiloAggiornamentoRequest("Mario Bianchi", "nuova@test.it", "vecchia123", "nuovaPwd123")
        );

        assertEquals("Mario Bianchi", aggiornato.nomeCompleto());
        assertEquals("nuova@test.it", aggiornato.email());
        Utente entity = utentiStore.get(creato.id());
        assertTrue(passwordEncoder.matches("nuovaPwd123", entity.getPasswordHash()));
        assertEquals(UtenteService.RUOLO_CUSTOMER, entity.getRuolo());
    }

    @Test
    void impostaStatoUtente_disabilitaAccountOrdinario() {
        UtenteDto creato = utenteService.registraUtente(
                new RegistrazioneRequest("mario", "mario@test.it", "segreta123", "Mario Rossi")
        );

        UtenteDto res = utenteService.impostaStatoUtente(creato.id(), false);

        assertFalse(res.attivo());
        assertFalse(utentiStore.get(creato.id()).isAttivo());
    }

    @Test
    void eliminaUtente_rifiutaEliminazioneAdmin() {
        Utente admin = new Utente();
        admin.setId(99L);
        admin.setUsername("admin");
        admin.setEmail("admin@test.it");
        admin.setNomeCompleto("Admin");
        admin.setRuolo(UtenteService.RUOLO_ADMIN);
        utentiStore.put(99L, admin);

        assertThrows(RichiestaNonValidaException.class, () -> utenteService.eliminaUtente(99L));
    }

    @Test
    void eliminaUtente_rimuoveCarrelloOrdiniEUtente() {
        UtenteDto creato = utenteService.registraUtente(
                new RegistrazioneRequest("mario", "mario@test.it", "segreta123", "Mario Rossi")
        );

        utenteService.eliminaUtente(creato.id());

        assertTrue(carrelloEliminato.get());
        assertTrue(ordiniEliminati.get());
        assertFalse(utentiStore.containsKey(creato.id()));
    }
}
