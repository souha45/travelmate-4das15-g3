package com.travelmate.hebergement.config;

import com.travelmate.hebergement.security.JwtAuthFilter;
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
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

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

    private final JwtAuthFilter jwtAuthFilter;

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> ecrire(req, res, HttpStatus.UNAUTHORIZED,
                                "Authentification requise : jeton absent, invalide ou expiré"))
                        .accessDeniedHandler((req, res, ex) -> ecrire(req, res, HttpStatus.FORBIDDEN,
                                "Accès refusé : votre rôle ne permet pas cette action")))
                .authorizeHttpRequests(a -> a
                        // --- Public ---
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/error").permitAll()
                        .requestMatchers(GET, "/api/accommodations/**").permitAll()
                        .requestMatchers(GET, "/api/accommodations/equipements/**").permitAll()

                        // --- Hébergements ---
                        .requestMatchers(GET, "/api/accommodations/moi").hasRole(PARTENAIRE)
                        .requestMatchers(POST, "/api/accommodations").hasAnyRole(PARTENAIRE, ADMIN)
                        .requestMatchers(PUT, "/api/accommodations/**").hasAnyRole(PARTENAIRE, ADMIN)
                        .requestMatchers(DELETE, "/api/accommodations/**").hasAnyRole(PARTENAIRE, ADMIN)

                        // --- Chambres ---
                        .requestMatchers(POST, "/api/accommodations/*/chambres").hasAnyRole(PARTENAIRE, ADMIN)
                        .requestMatchers(PUT, "/api/accommodations/chambres/**").hasAnyRole(PARTENAIRE, ADMIN)
                        .requestMatchers(DELETE, "/api/accommodations/chambres/**").hasAnyRole(PARTENAIRE, ADMIN)

                        // --- Réservations ---
                        .requestMatchers(POST, "/api/accommodations/reservations/**").hasAnyRole(VOYAGEUR, ADMIN)
                        .requestMatchers(GET, "/api/accommodations/reservations/moi").hasAnyRole(VOYAGEUR, ADMIN)
                        .requestMatchers(PUT, "/api/accommodations/reservations/**").hasAnyRole(VOYAGEUR, ADMIN)
                        .requestMatchers(DELETE, "/api/accommodations/reservations/**").hasAnyRole(VOYAGEUR, ADMIN)

                        // --- Avis ---
                        .requestMatchers(POST, "/api/accommodations/avis").hasAnyRole(VOYAGEUR, ADMIN)
                        .requestMatchers(PUT, "/api/accommodations/avis/**").hasAnyRole(VOYAGEUR, ADMIN)
                        .requestMatchers(DELETE, "/api/accommodations/avis/**").hasAnyRole(VOYAGEUR, ADMIN)

                        // --- Photos ---
                        .requestMatchers(POST, "/api/accommodations/photos").hasAnyRole(PARTENAIRE, ADMIN)
                        .requestMatchers(PUT, "/api/accommodations/photos/**").hasAnyRole(PARTENAIRE, ADMIN)
                        .requestMatchers(DELETE, "/api/accommodations/photos/**").hasAnyRole(PARTENAIRE, ADMIN)

                        // --- Équipements (admin) ---
                        .requestMatchers(POST, "/api/accommodations/equipements").hasRole(ADMIN)
                        .requestMatchers(PUT, "/api/accommodations/equipements/**").hasRole(ADMIN)
                        .requestMatchers(DELETE, "/api/accommodations/equipements/**").hasRole(ADMIN)

                        // Tout le reste : authentifié, la propriété est vérifiée dans les contrôleurs
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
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
