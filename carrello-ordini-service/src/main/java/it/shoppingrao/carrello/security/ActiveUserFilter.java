package it.shoppingrao.carrello.security;

import it.shoppingrao.carrello.model.Utente;
import it.shoppingrao.carrello.repository.UtenteRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

/**
 * Verifica ad ogni richiesta che l'utente autenticato esista ancora nel DB e sia attivo.
 * Se un amministratore disabilita o cancella l'account mentre la sessione è aperta,
 * la sessione viene invalidata immediatamente e l'accesso viene bloccato.
 */
@Component
public class ActiveUserFilter extends OncePerRequestFilter {

    private final UtenteRepository utenteRepository;

    public ActiveUserFilter(UtenteRepository utenteRepository) {
        this.utenteRepository = utenteRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            Optional<Utente> utenteOpt = utenteRepository.findByUsernameIgnoreCase(auth.getName());
            if (utenteOpt.isEmpty() || !utenteOpt.get().isAttivo()) {
                SecurityContextHolder.clearContext();
                HttpSession session = request.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
                String uri = request.getRequestURI();
                if (uri.startsWith("/api/")) {
                    SecurityResponseUtils.writeUnauthorized(request, response,
                            "Account disabilitato o non più attivo. Effettua nuovamente il login.");
                    return;
                }
                response.sendRedirect("/login.html?error=disabled");
                return;
            }
        }
        filterChain.doFilter(request, response);
    }
}
