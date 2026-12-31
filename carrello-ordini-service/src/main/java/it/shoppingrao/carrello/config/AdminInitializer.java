package it.shoppingrao.carrello.config;

import it.shoppingrao.carrello.model.Utente;
import it.shoppingrao.carrello.repository.UtenteRepository;
import it.shoppingrao.carrello.service.UtenteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Inizializza l'account amministratore di prova all'avvio se non presente nel database.
 */
@Component
public class AdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    private final UtenteRepository utenteRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.username:admin_utenti}")
    private String adminUsername;

    @Value("${app.admin.email:admin.utenti@shoppingrao.local}")
    private String adminEmail;

    @Value("${app.admin.password:}")
    private String adminPassword;

    @Value("${app.admin.nome:Amministratore Utenti}")
    private String adminNome;

    public AdminInitializer(UtenteRepository utenteRepository, PasswordEncoder passwordEncoder) {
        this.utenteRepository = utenteRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (adminPassword == null || adminPassword.isBlank()) {
            return;
        }
        if (utenteRepository.existsByUsernameIgnoreCase(adminUsername)
                || utenteRepository.existsByEmailIgnoreCase(adminEmail)) {
            return;
        }
        Utente admin = new Utente();
        admin.setUsername(adminUsername);
        admin.setEmail(adminEmail);
        admin.setNomeCompleto(adminNome);
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setRuolo(UtenteService.RUOLO_ADMIN);
        admin.setAttivo(true);
        utenteRepository.save(admin);
        log.info("Account amministratore '{}' predisposto nel database.", adminUsername);
    }
}
