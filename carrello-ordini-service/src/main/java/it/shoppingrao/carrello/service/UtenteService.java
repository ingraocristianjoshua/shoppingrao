package it.shoppingrao.carrello.service;

import it.shoppingrao.carrello.model.Utente;
import it.shoppingrao.carrello.repository.UtenteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestisce la risoluzione dell'utente corrente.
 * Nel Rilascio 2 utilizza l'utente guest predefinito; nel Rilascio 3 verrà collegato alla sessione/login.
 */
@Service
public class UtenteService {

    public static final String GUEST_USERNAME = "guest";

    private final UtenteRepository utenteRepository;

    public UtenteService(UtenteRepository utenteRepository) {
        this.utenteRepository = utenteRepository;
    }

    @Transactional
    public Utente getUtenteCorrente() {
        return utenteRepository.findByUsername(GUEST_USERNAME)
                .orElseGet(() -> {
                    Utente guest = new Utente();
                    guest.setUsername(GUEST_USERNAME);
                    guest.setEmail("guest@shoppingrao.it");
                    guest.setNomeCompleto("Cliente Ospite");
                    guest.setRuolo("GUEST");
                    guest.setAttivo(true);
                    return utenteRepository.save(guest);
                });
    }
}
