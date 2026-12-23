package com.travelmate.api_gateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(ex -> ex
                        .pathMatchers(HttpMethod.OPTIONS).permitAll()          // pré-requêtes CORS d'Angular
                        .pathMatchers("/swagger-ui.html", "/swagger-ui/**", "/webjars/**",
                                "/docs/**", "/v3/api-docs/**").permitAll()
                        .pathMatchers("/api/auth/**").permitAll()
                        .pathMatchers(HttpMethod.GET, "/api/aeroports/**", "/api/compagnies/**", "/api/vols/**").permitAll()
                        .pathMatchers(HttpMethod.GET, "/api/destinations/**", "/api/activites/**", "/api/avis/**", "/api/favoris/**").permitAll()
                        .pathMatchers("/api/admin/**").hasRole("ADMINISTRATEUR")
                        .pathMatchers("/api/users/**").authenticated()
                        .pathMatchers(HttpMethod.GET, "/api/transports/vehicules/**", "/api/transports/avis/**").permitAll()
                        // --- Hébergement ---
                        .pathMatchers(HttpMethod.GET, "/api/accommodations/**", "/api/accommodations/equipements/**").permitAll()
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(convertisseurKeycloak())))
                .build();
    }

    private static Collection<GrantedAuthority> rolesKeycloak(Jwt jwt) {
        List<GrantedAuthority> autorites = new ArrayList<>();
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        if (realmAccess != null && realmAccess.get("roles") instanceof Collection<?> roles) {
            for (Object role : roles) {
                autorites.add(new SimpleGrantedAuthority("ROLE_" + role));
            }
        }
        return autorites;
    }

    private static Converter<Jwt, Mono<AbstractAuthenticationToken>> convertisseurKeycloak() {
        JwtAuthenticationConverter delegue = new JwtAuthenticationConverter();
        delegue.setJwtGrantedAuthoritiesConverter(SecurityConfig::rolesKeycloak);
        return new ReactiveJwtAuthenticationConverterAdapter(delegue);
    }
}