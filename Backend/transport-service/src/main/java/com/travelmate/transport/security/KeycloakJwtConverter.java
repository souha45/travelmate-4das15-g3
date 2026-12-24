package com.travelmate.transport.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Transforme un jeton Keycloak déjà validé (signature, émetteur, expiration) en l'authentification
 * attendue par CurrentUser : principal = userId (Long), autorités ROLE_x et TYPE_x.
 */
public class KeycloakJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        List<GrantedAuthority> autorites = new ArrayList<>();

        // Rôles de realm Keycloak : { "realm_access": { "roles": ["PARTENAIRE", ...] } }
        addRoles(jwt.getClaimAsMap("realm_access"), autorites);

        // Rôles du client transport-service : { "resource_access": { "transport-service": { "roles": [...] } } }
        Map<String, Object> access = jwt.getClaimAsMap("resource_access");
        if (access != null && access.get("transport-service") instanceof Map<?, ?> client) {
            addRoles(client, autorites);
        }

        // Type de partenaire (LOUEUR_VOITURE...) : claim ajouté par le mapper Keycloak
        String type = jwt.getClaimAsString("typePartenaire");
        if (type != null && !type.isBlank()) {
            autorites.add(new SimpleGrantedAuthority("TYPE_" + type));
        }

        // Sans claim userId (ex : jeton client_credentials), le principal est un texte :
        // CurrentUser.id() lèvera 401 et les opérations "utilisateur" seront refusées.
        Object principal = lireUserId(jwt);
        if (principal == null) {
            principal = jwt.getSubject();
        }
        return new UsernamePasswordAuthenticationToken(principal, jwt, autorites);
    }

    private void addRoles(Map<?, ?> source, List<GrantedAuthority> roles) {
        if (source != null && source.get("roles") instanceof Collection<?> list) {
            list.forEach(r -> roles.add(new SimpleGrantedAuthority("ROLE_" + r.toString().toUpperCase())));
        }
    }

    private Long lireUserId(Jwt jwt) {
        Object claim = jwt.getClaim("userId");
        if (claim instanceof Number n) {
            return n.longValue();
        }
        if (claim instanceof String s) {
            try {
                return Long.valueOf(s.trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }
}