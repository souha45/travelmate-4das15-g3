package com.travelmate.destination_service.config;

import com.travelmate.destination_service.security.KeycloakJwtConverter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;
import java.time.LocalDateTime;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, KeycloakJwtConverter converter) throws Exception {
        AuthenticationEntryPoint non401 = (req, res, ex) ->
                ecrire(res, HttpStatus.UNAUTHORIZED, "Jeton absent ou invalide");
        AccessDeniedHandler non403 = (req, res, ex) ->
                ecrire(res, HttpStatus.FORBIDDEN, "Accès interdit");

        http.csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/destinations/**", "/api/activites/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/activites/*/avis").authenticated()
                        .requestMatchers("/api/avis/**", "/api/favoris/**").authenticated()
                        .requestMatchers("/api/destinations/**", "/api/activites/**").hasRole("ADMINISTRATEUR")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.jwtAuthenticationConverter(converter))
                        .authenticationEntryPoint(non401)
                        .accessDeniedHandler(non403))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(non401)
                        .accessDeniedHandler(non403));
        return http.build();
    }

    private static void ecrire(HttpServletResponse res, HttpStatus s, String message) throws IOException {
        res.setStatus(s.value());
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"status\":" + s.value() + ",\"error\":\"" + s.name()
                + "\",\"message\":\"" + message + "\",\"timestamp\":\"" + LocalDateTime.now() + "\"}");
    }
}