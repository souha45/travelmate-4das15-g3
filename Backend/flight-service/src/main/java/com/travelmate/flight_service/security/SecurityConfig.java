package com.travelmate.flight_service.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;
import java.time.LocalDateTime;

import static org.springframework.http.HttpMethod.*;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private static final String ADMIN = "ADMINISTRATEUR";
    private static final String PARTENAIRE = "PARTENAIRE";
    private static final String VOYAGEUR = "VOYAGEUR";

    private final KeycloakJwtConverter keycloakJwtConverter;

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        // Mêmes réponses JSON qu'avant, utilisées aussi quand le jeton est invalide ou expiré
        AuthenticationEntryPoint nonAuthentifie = (req, res, ex) -> ecrire(req, res, HttpStatus.UNAUTHORIZED,
                "Authentification requise : jeton absent, invalide ou expiré");
        AccessDeniedHandler interdit = (req, res, ex) -> ecrire(req, res, HttpStatus.FORBIDDEN,
                "Accès refusé : votre rôle ne permet pas cette action");

        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(nonAuthentifie)
                        .accessDeniedHandler(interdit))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/internal/**").permitAll()

                        // --- Public ---
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/error").permitAll()
                        .requestMatchers(GET, "/api/vols/recherche").permitAll()
                        .requestMatchers(GET, "/api/aeroports/**").permitAll()

                        // --- Compagnies ---
                        .requestMatchers(GET, "/api/compagnies/moi").hasRole(PARTENAIRE)
                        .requestMatchers(GET, "/api/compagnies", "/api/compagnies/*").permitAll()
                        .requestMatchers(POST, "/api/compagnies").hasRole(PARTENAIRE)
                        .requestMatchers(PUT, "/api/compagnies/*/suspendre").hasRole(ADMIN)
                        .requestMatchers(PUT, "/api/compagnies/*", "/api/compagnies/*/reactiver").hasAnyRole(PARTENAIRE, ADMIN)
                        .requestMatchers(DELETE, "/api/compagnies/*").hasAnyRole(PARTENAIRE, ADMIN)

                        // --- Aéroports (données de référence gérées par l'admin) ---
                        .requestMatchers(POST, "/api/aeroports").hasRole(ADMIN)
                        .requestMatchers(PUT, "/api/aeroports/*").hasRole(ADMIN)
                        .requestMatchers(DELETE, "/api/aeroports/*").hasRole(ADMIN)

                        // --- Vols ---
                        .requestMatchers(POST, "/api/vols").hasRole(PARTENAIRE)
                        .requestMatchers(GET, "/api/vols").hasAnyRole(PARTENAIRE, ADMIN)
                        .requestMatchers(PUT, "/api/vols/*/approuver", "/api/vols/*/suspendre").hasRole(ADMIN)
                        .requestMatchers(PUT, "/api/vols/*", "/api/vols/*/retarder", "/api/vols/*/annuler").hasAnyRole(PARTENAIRE, ADMIN)
                        .requestMatchers(DELETE, "/api/vols/*").hasAnyRole(PARTENAIRE, ADMIN)

                        // --- Réservations ---
                        .requestMatchers(POST, "/api/reservations").hasRole(VOYAGEUR)
                        .requestMatchers(PUT, "/api/reservations/*/expirer").hasRole(ADMIN)

                        .anyRequest().authenticated())
                // NOUVEAU : flight est un "resource server" : Spring valide le jeton Keycloak
                // (signature, émetteur, expiration) puis notre convertisseur construit l'utilisateur.
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.jwtAuthenticationConverter(keycloakJwtConverter))
                        .authenticationEntryPoint(nonAuthentifie)
                        .accessDeniedHandler(interdit));
        return http.build();
    }

    /** Réponse JSON au même format que ErrorResponse. */
    private void ecrire(HttpServletRequest req, HttpServletResponse res, HttpStatus status, String message)
            throws IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write(String.format(
                "{\"timestamp\":\"%s\",\"status\":%d,\"erreur\":\"%s\",\"message\":\"%s\",\"chemin\":\"%s\",\"details\":null}",
                LocalDateTime.now(), status.value(), status.getReasonPhrase(), message, req.getRequestURI()));
    }
}