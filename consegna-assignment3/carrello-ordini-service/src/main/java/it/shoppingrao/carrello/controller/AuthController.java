package it.shoppingrao.carrello.controller;

import it.shoppingrao.carrello.dto.LoginRequest;
import it.shoppingrao.carrello.dto.RegistrazioneRequest;
import it.shoppingrao.carrello.dto.UtenteDto;
import it.shoppingrao.carrello.exception.RichiestaNonValidaException;
import it.shoppingrao.carrello.service.UtenteService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Controller REST per registrazione, login, logout e verifica sessione corrente.
 */
@RestController
@RequestMapping(value = "/api/auth", produces = MediaType.APPLICATION_JSON_VALUE)
public class AuthController {

    private final UtenteService utenteService;
    private final AuthenticationManager authenticationManager;
    private final SessionRegistry sessionRegistry;
    private final SecurityContextRepository securityContextRepository =
            new HttpSessionSecurityContextRepository();

    public AuthController(UtenteService utenteService,
                          AuthenticationManager authenticationManager,
                          SessionRegistry sessionRegistry) {
        this.utenteService = utenteService;
        this.authenticationManager = authenticationManager;
        this.sessionRegistry = sessionRegistry;
    }

    @PostMapping("/register")
    public ResponseEntity<UtenteDto> register(@RequestBody RegistrazioneRequest request) {
        UtenteDto creato = utenteService.registraUtente(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(creato);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request,
                                   HttpServletRequest httpRequest,
                                   HttpServletResponse httpResponse) {
        if (request == null || request.username() == null || request.username().isBlank()
                || request.password() == null || request.password().isBlank()) {
            throw new RichiestaNonValidaException("Inserisci username e password.");
        }

        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username().trim(), request.password())
            );
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            HttpSession existingSession = httpRequest.getSession(false);
            if (existingSession != null) {
                sessionRegistry.removeSessionInformation(existingSession.getId());
                httpRequest.changeSessionId();
            }
            securityContextRepository.saveContext(context, httpRequest, httpResponse);
            HttpSession session = httpRequest.getSession(true);
            sessionRegistry.registerNewSession(session.getId(), auth.getPrincipal());

            UtenteDto profilo = utenteService.getProfiloCorrente();
            return ResponseEntity.ok(profilo);
        } catch (DisabledException ex) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("codice", "ACCOUNT_DISABLED",
                            "messaggio", "Account disabilitato. Contatta l'amministratore."));
        } catch (BadCredentialsException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("codice", "INVALID_CREDENTIALS",
                            "messaggio", "Username o password non validi."));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            sessionRegistry.removeSessionInformation(session.getId());
            session.invalidate();
        }
        return ResponseEntity.ok(Map.of("messaggio", "Logout effettuato con successo."));
    }

    @GetMapping("/me")
    public ResponseEntity<?> me() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return ResponseEntity.ok(Map.of("authenticated", false));
        }
        try {
            UtenteDto utente = utenteService.getProfiloCorrente();
            return ResponseEntity.ok(Map.of(
                    "authenticated", true,
                    "id", utente.id(),
                    "username", utente.username(),
                    "email", utente.email(),
                    "nomeCompleto", utente.nomeCompleto(),
                    "ruolo", utente.ruolo()
            ));
        } catch (Exception ex) {
            return ResponseEntity.ok(Map.of("authenticated", false));
        }
    }
}
