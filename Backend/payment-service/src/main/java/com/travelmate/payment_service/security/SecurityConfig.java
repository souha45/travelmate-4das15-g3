package com.travelmate.payment_service.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(this::extractAuthorities);

        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**",
                                "/error"
                        ).permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(converter)));
        return http.build();
    }

    private Collection<GrantedAuthority> extractAuthorities(Jwt jwt) {
        List<GrantedAuthority> authorities = new ArrayList<>();

        // 1) realm_access.roles
        Map<String, Object> realm = jwt.getClaimAsMap("realm_access");
        if (realm != null && realm.get("roles") instanceof Collection<?> roles) {
            roles.forEach(r -> addRole(authorities, r.toString()));
        }

        // 2) resource_access.<client>.roles
        Map<String, Object> resourceAccess = jwt.getClaimAsMap("resource_access");
        if (resourceAccess != null) {
            resourceAccess.values().forEach(clientObj -> {
                if (clientObj instanceof Map<?, ?> client
                        && client.get("roles") instanceof Collection<?> roles) {
                    roles.forEach(r -> addRole(authorities, r.toString()));
                }
            });
        }

        // 3) claim "role" (String)
        Object roleClaim = jwt.getClaims().get("role");
        if (roleClaim instanceof String roleStr && !roleStr.isBlank()) {
            addRole(authorities, roleStr);
        }

        // 4) claim "roles" (List)
        Object rolesClaim = jwt.getClaims().get("roles");
        if (rolesClaim instanceof Collection<?> roles) {
            roles.forEach(r -> addRole(authorities, r.toString()));
        }

        // 5) scope OAuth2
        Object scopeClaim = jwt.getClaims().get("scope");
        if (scopeClaim instanceof String scopeStr) {
            for (String s : scopeStr.split(" ")) {
                if (!s.isBlank()) {
                    authorities.add(new SimpleGrantedAuthority("SCOPE_" + s));
                }
            }
        } else if (scopeClaim instanceof Collection<?> scopeList) {
            scopeList.forEach(s -> authorities.add(
                    new SimpleGrantedAuthority("SCOPE_" + s.toString())));
        }

        // Debug : à retirer en prod
        System.out.println("=== JWT AUTHORITIES ===");
        authorities.forEach(a -> System.out.println("  " + a.getAuthority()));
        System.out.println("=======================");

        return authorities;
    }

    /**
     * Normalise un rôle Keycloak en autorité Spring.
     * Mapping des rôles métier TravelMate vers rôles techniques :
     *   VOYAGEUR       -> ROLE_user
     *   ADMINISTRATEUR -> ROLE_admin
     *   PARTENAIRE     -> ROLE_partenaire
     */
    private void addRole(List<GrantedAuthority> authorities, String rawRole) {
        if (rawRole == null || rawRole.isBlank()) return;

        String role = rawRole.trim().toLowerCase();
        if (role.startsWith("role_")) {
            role = role.substring("role_".length());
        }

        role = switch (role) {
            case "voyageur" -> "user";
            case "administrateur" -> "admin";
            case "partenaire" -> "partenaire";
            default -> role;
        };

        String authority = "ROLE_" + role;
        boolean exists = authorities.stream()
                .anyMatch(a -> a.getAuthority().equals(authority));
        if (!exists) {
            authorities.add(new SimpleGrantedAuthority(authority));
        }
    }
}