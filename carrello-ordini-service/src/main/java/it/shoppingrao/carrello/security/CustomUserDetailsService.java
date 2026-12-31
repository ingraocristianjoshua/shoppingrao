package it.shoppingrao.carrello.security;

import it.shoppingrao.carrello.model.Utente;
import it.shoppingrao.carrello.repository.UtenteRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Carica gli utenti dal database relazionale tramite Spring Data JPA per Spring Security.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UtenteRepository utenteRepository;

    public CustomUserDetailsService(UtenteRepository utenteRepository) {
        this.utenteRepository = utenteRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Utente utente = utenteRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException("Utente non trovato: " + username));

        if (utente.getPasswordHash() == null || "GUEST".equalsIgnoreCase(utente.getRuolo())) {
            throw new UsernameNotFoundException("Account non abilitato al login: " + username);
        }

        return User.withUsername(utente.getUsername())
                .password(utente.getPasswordHash())
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + utente.getRuolo())))
                .disabled(!utente.isAttivo())
                .build();
    }
}
