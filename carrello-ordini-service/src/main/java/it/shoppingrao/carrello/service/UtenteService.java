package it.shoppingrao.carrello.service;

import it.shoppingrao.carrello.dto.ProfiloAggiornamentoRequest;
import it.shoppingrao.carrello.dto.RegistrazioneRequest;
import it.shoppingrao.carrello.dto.UtenteDto;
import it.shoppingrao.carrello.exception.ConflittoRisorsaException;
import it.shoppingrao.carrello.exception.RichiestaNonValidaException;
import it.shoppingrao.carrello.exception.RisorsaNonTrovataException;
import it.shoppingrao.carrello.model.Ordine;
import it.shoppingrao.carrello.model.Utente;
import it.shoppingrao.carrello.repository.CarrelloElementoRepository;
import it.shoppingrao.carrello.repository.OrdineRepository;
import it.shoppingrao.carrello.repository.UtenteRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Gestisce risoluzione dell'utente autenticato, registrazione, profilo e amministrazione utenti.
 */
@Service
public class UtenteService {

    public static final String RUOLO_CUSTOMER = "CUSTOMER";
    public static final String RUOLO_ADMIN = "ADMIN";

    private static final int MAX_BYTE_PASSWORD = 72; // limite dell'algoritmo BCrypt

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9._-]{3,80}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final UtenteRepository utenteRepository;
    private final CarrelloElementoRepository carrelloRepository;
    private final OrdineRepository ordineRepository;
    private final PasswordEncoder passwordEncoder;
    private final SessionRegistry sessionRegistry;

    public UtenteService(UtenteRepository utenteRepository,
                         CarrelloElementoRepository carrelloRepository,
                         OrdineRepository ordineRepository,
                         PasswordEncoder passwordEncoder,
                         SessionRegistry sessionRegistry) {
        this.utenteRepository = utenteRepository;
        this.carrelloRepository = carrelloRepository;
        this.ordineRepository = ordineRepository;
        this.passwordEncoder = passwordEncoder;
        this.sessionRegistry = sessionRegistry;
    }

    @Transactional(readOnly = true)
    public Utente getUtenteCorrente() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            throw new AccessDeniedException("Autenticazione richiesta.");
        }
        Utente utente = utenteRepository.findByUsernameIgnoreCase(auth.getName())
                .orElseThrow(() -> new AccessDeniedException("Utente non trovato."));
        if (!utente.isAttivo()) {
            throw new AccessDeniedException("Account disabilitato.");
        }
        return utente;
    }

    @Transactional
    public UtenteDto registraUtente(RegistrazioneRequest request) {
        if (request == null) {
            throw new RichiestaNonValidaException("Dati di registrazione mancanti.");
        }
        String username = normalize(request.username());
        String email = normalize(request.email());
        String nomeCompleto = normalize(request.nomeCompleto());
        String password = request.password();

        if (username == null || !USERNAME_PATTERN.matcher(username).matches()) {
            throw new RichiestaNonValidaException(
                    "Username non valido: usare da 3 a 80 caratteri (lettere, numeri, punto, trattino o underscore).");
        }
        validaEmail(email);
        validaNomeCompleto(nomeCompleto);
        validaPassword(password, "La password deve contenere almeno 6 caratteri.");

        if (utenteRepository.existsByUsernameIgnoreCase(username)) {
            throw new ConflittoRisorsaException("Username già in uso.");
        }
        if (utenteRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflittoRisorsaException("Indirizzo email già registrato.");
        }

        Utente nuovo = new Utente();
        nuovo.setUsername(username);
        nuovo.setEmail(email);
        nuovo.setNomeCompleto(nomeCompleto);
        nuovo.setPasswordHash(passwordEncoder.encode(password));
        nuovo.setRuolo(RUOLO_CUSTOMER);
        nuovo.setAttivo(true);

        return UtenteDto.fromEntity(utenteRepository.save(nuovo));
    }

    @Transactional(readOnly = true)
    public UtenteDto getProfiloCorrente() {
        return UtenteDto.fromEntity(getUtenteCorrente());
    }

    @Transactional
    public UtenteDto aggiornaProfilo(ProfiloAggiornamentoRequest request) {
        if (request == null) {
            throw new RichiestaNonValidaException("Dati profilo mancanti.");
        }
        Utente utente = getUtenteCorrente();

        String nomeCompleto = normalize(request.nomeCompleto());
        String email = normalize(request.email());
        validaNomeCompleto(nomeCompleto);
        validaEmail(email);

        if (utenteRepository.existsByEmailIgnoreCaseAndIdNot(email, utente.getId())) {
            throw new ConflittoRisorsaException("Indirizzo email già utilizzato da un altro account.");
        }

        if (request.nuovaPassword() != null && !request.nuovaPassword().isEmpty()) {
            if (request.passwordAttuale() == null
                    || !passwordEncoder.matches(request.passwordAttuale(), utente.getPasswordHash())) {
                throw new RichiestaNonValidaException("La password attuale non è corretta.");
            }
            validaPassword(request.nuovaPassword(), "La nuova password deve contenere almeno 6 caratteri.");
            utente.setPasswordHash(passwordEncoder.encode(request.nuovaPassword()));
        }

        utente.setNomeCompleto(nomeCompleto);
        utente.setEmail(email);

        return UtenteDto.fromEntity(utenteRepository.save(utente));
    }

    @Transactional(readOnly = true)
    public List<UtenteDto> getUtentiOrdinari() {
        return utenteRepository.findByRuoloOrderByDataCreazioneDesc(RUOLO_CUSTOMER)
                .stream()
                .map(UtenteDto::fromEntity)
                .toList();
    }

    @Transactional
    public UtenteDto impostaStatoUtente(Long id, boolean attivo) {
        Utente utente = getUtenteOrdinarioById(id);
        utente.setAttivo(attivo);
        Utente salvato = utenteRepository.save(utente);
        if (!attivo) {
            invalidaSessioniUtente(salvato.getUsername());
        }
        return UtenteDto.fromEntity(salvato);
    }

    @Transactional
    public void eliminaUtente(Long id) {
        Utente utente = getUtenteOrdinarioById(id);
        invalidaSessioniUtente(utente.getUsername());

        carrelloRepository.deleteByUtenteId(utente.getId());
        List<Ordine> ordiniUtente = ordineRepository.findByUtenteId(utente.getId());
        if (!ordiniUtente.isEmpty()) {
            ordineRepository.deleteAll(ordiniUtente);
        }
        utenteRepository.delete(utente);
    }

    private Utente getUtenteOrdinarioById(Long id) {
        if (id == null || id <= 0) {
            throw new RichiestaNonValidaException("ID utente non valido.");
        }
        Utente utente = utenteRepository.findById(id)
                .orElseThrow(() -> new RisorsaNonTrovataException("Utente #" + id + " non trovato."));
        if (!RUOLO_CUSTOMER.equalsIgnoreCase(utente.getRuolo())) {
            throw new RichiestaNonValidaException("Operazione consentita solo sugli account ordinari.");
        }
        return utente;
    }

    private void invalidaSessioniUtente(String username) {
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof UserDetails userDetails
                    && userDetails.getUsername().equalsIgnoreCase(username)) {
                for (SessionInformation session : sessionRegistry.getAllSessions(principal, false)) {
                    session.expireNow();
                }
            }
        }
    }

    private String normalize(String value) {
        return value == null ? null : value.trim();
    }

    private void validaEmail(String email) {
        if (email == null || email.length() > 160 || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new RichiestaNonValidaException("Indirizzo email non valido.");
        }
    }

    private void validaNomeCompleto(String nomeCompleto) {
        if (nomeCompleto == null || nomeCompleto.isBlank() || nomeCompleto.length() > 160) {
            throw new RichiestaNonValidaException("Il nome completo è obbligatorio (massimo 160 caratteri).");
        }
    }

    private void validaPassword(String password, String message) {
        if (password == null || password.isBlank() || password.length() < 6) {
            throw new RichiestaNonValidaException(message);
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTE_PASSWORD) {
            throw new RichiestaNonValidaException(
                    "La password è troppo lunga: massimo 72 caratteri (meno se contiene lettere accentate o emoji).");
        }
    }
}
