package com.travelmate.hebergement.config;


import com.travelmate.hebergement.security.KeycloakJwtConverter;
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
                        // 1. Public (Swagger et error)
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/error").permitAll()

                        // 2. GET /api/accommodations/moi -> PARTENAIRE
                        .requestMatchers(GET, "/api/accommodations/moi").hasRole(PARTENAIRE)

                        // 3. GET /api/accommodations/reservations -> ADMINISTRATEUR
                        .requestMatchers(GET, "/api/accommodations/reservations").hasRole(ADMIN)

                        // 4. /api/accommodations/reservations/** (toutes méthodes) -> VOYAGEUR, PARTENAIRE ou ADMINISTRATEUR
                        .requestMatchers("/api/accommodations/reservations/**").hasAnyRole(VOYAGEUR, PARTENAIRE, ADMIN)

                        // 5. POST, PUT, DELETE sur /api/accommodations/avis et /api/accommodations/avis/** -> VOYAGEUR ou ADMINISTRATEUR
                        .requestMatchers(POST, "/api/accommodations/avis").hasAnyRole(VOYAGEUR, ADMIN)
                        .requestMatchers(PUT, "/api/accommodations/avis/**").hasAnyRole(VOYAGEUR, ADMIN)
                        .requestMatchers(DELETE, "/api/accommodations/avis/**").hasAnyRole(VOYAGEUR, ADMIN)

                        // 6. POST, PUT, DELETE sur /api/accommodations/equipements et /api/accommodations/equipements/** -> ADMINISTRATEUR
                        .requestMatchers(POST, "/api/accommodations/equipements").hasRole(ADMIN)
                        .requestMatchers(PUT, "/api/accommodations/equipements/**").hasRole(ADMIN)
                        .requestMatchers(DELETE, "/api/accommodations/equipements/**").hasRole(ADMIN)

                        // 7. POST, PUT, DELETE sur /api/accommodations/photos et /photos/** -> PARTENAIRE ou ADMINISTRATEUR
                        .requestMatchers(POST, "/api/accommodations/photos").hasAnyRole(PARTENAIRE, ADMIN)
                        .requestMatchers(PUT, "/api/accommodations/photos/**").hasAnyRole(PARTENAIRE, ADMIN)
                        .requestMatchers(DELETE, "/api/accommodations/photos/**").hasAnyRole(PARTENAIRE, ADMIN)

                        // 8. POST /api/accommodations et POST /api/accommodations/*/chambres ; PUT et DELETE /api/accommodations/** -> PARTENAIRE ou ADMINISTRATEUR
                        .requestMatchers(POST, "/api/accommodations").hasAnyRole(PARTENAIRE, ADMIN)
                        .requestMatchers(POST, "/api/accommodations/*/chambres").hasAnyRole(PARTENAIRE, ADMIN)
                        .requestMatchers(PUT, "/api/accommodations/**").hasAnyRole(PARTENAIRE, ADMIN)
                        .requestMatchers(DELETE, "/api/accommodations/**").hasAnyRole(PARTENAIRE, ADMIN)

                        // 9. GET /api/accommodations/** -> permitAll
                        .requestMatchers(GET, "/api/accommodations/**").permitAll()

                        // 10. Tout le reste : authentifié
                        .anyRequest().authenticated())
                // NOUVEAU : hebergement est un "resource server" : Spring valide le jeton Keycloak
                // (signature, émetteur, expiration) puis notre convertisseur construit l'utilisateur.
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.jwtAuthenticationConverter(keycloakJwtConverter))
                        .authenticationEntryPoint(nonAuthentifie)
                        .accessDeniedHandler(interdit));
        return http.build();
    }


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
