package com.travelmate.transport.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public class KeycloakJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        List<GrantedAuthority> roles = new ArrayList<>();

        // Rôles du realm (ADMINISTRATEUR, PARTENAIRE, VOYAGEUR)
        addRoles(jwt.getClaimAsMap("realm_access"), roles);

        // Rôles du client transport-service
        Map<String, Object> access = jwt.getClaimAsMap("resource_access");
        if (access != null && access.get("transport-service") instanceof Map<?, ?> client) {
            addRoles(client, roles);
        }

        return new JwtAuthenticationToken(jwt, roles);
    }

    private void addRoles(Map<?, ?> source, List<GrantedAuthority> roles) {
        if (source != null && source.get("roles") instanceof Collection<?> list) {
            list.forEach(r -> roles.add(new SimpleGrantedAuthority("ROLE_" + r.toString().toUpperCase())));
        }
    }
}