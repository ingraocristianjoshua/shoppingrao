package it.shoppingrao.carrello.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.session.HttpSessionEventPublisher;

/**
 * Configurazione centrale di Spring Security per autenticazione e controllo accessi.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, ActiveUserFilter activeUserFilter) throws Exception {
        // Con il nome attributo a null il token viene generato subito: così il cookie XSRF-TOKEN
        // arriva già con la prima pagina e non solo quando il server legge il token
        CsrfTokenRequestAttributeHandler csrfHandler = new CsrfTokenRequestAttributeHandler();
        csrfHandler.setCsrfRequestAttributeName(null);

        http
                // Il cookie deve essere leggibile da JavaScript: common.js lo copia nell'header X-XSRF-TOKEN
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(csrfHandler)
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/",
                                "/index.html",
                                "/login.html",
                                "/register.html",
                                "/error",
                                "/css/**",
                                "/js/**",
                                "/immagini/**",
                                "/favicon.ico"
                        ).permitAll()
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/admin.html", "/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/carrello.html", "/ordini.html", "/conferma.html", "/profilo.html").authenticated()
                        .requestMatchers(
                                "/api/carrello", "/api/carrello/**",
                                "/api/ordini", "/api/ordini/**",
                                "/api/profilo", "/api/profilo/**"
                        ).authenticated()
                        .anyRequest().authenticated()
                )
                .sessionManagement(sm -> sm
                        .maximumSessions(-1)
                        .sessionRegistry(sessionRegistry())
                        // Sessione chiusa dall'amministratore (account disabilitato o cancellato):
                        // senza questa strategia Spring risponderebbe 200 con un testo predefinito in inglese
                        .expiredSessionStrategy(event -> SecurityResponseUtils.writeAccountNonAttivo(
                                event.getRequest(), event.getResponse()))
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) -> {
                            if (request.getRequestURI().startsWith("/api/")) {
                                SecurityResponseUtils.writeUnauthorized(request, response,
                                        "Autenticazione richiesta per accedere a questa risorsa.");
                            } else {
                                response.sendRedirect("/login.html");
                            }
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            if (request.getRequestURI().startsWith("/api/")) {
                                SecurityResponseUtils.writeForbidden(request, response,
                                        accessDeniedException instanceof CsrfException
                                                ? "Token di sicurezza mancante o non valido. Ricarica la pagina e riprova."
                                                : "Accesso negato: permessi insufficienti.");
                            } else {
                                SecurityResponseUtils.writeForbiddenHtml(response);
                            }
                        })
                )
                .addFilterAfter(activeUserFilter, AnonymousAuthenticationFilter.class);

        return http.build();
    }
}
