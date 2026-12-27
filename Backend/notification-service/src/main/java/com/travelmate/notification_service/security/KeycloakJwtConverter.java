package com.travelmate.notification_service.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Transforme le JWT Keycloak en authentification Spring :
 * - principal = id numérique de user-service (Long), pour que CurrentUser.id() reste inchangé ;
 * - autorités = rôles du realm préfixés par ROLE_.
 */
@Component
public class KeycloakJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        return new UsernamePasswordAuthenticationToken(extraireUserId(jwt), jwt, extraireRoles(jwt));
    }

    /** À ADAPTER : le nom du claim qui porte l'id de user-service (voir jwt.io). */
    private Object extraireUserId(Jwt jwt) {
        for (String claim : List.of("userId", "user_id")) {
            Object v = jwt.getClaim(claim);
            if (v instanceof Number n) return n.longValue();
            if (v instanceof String s) {
                try { return Long.valueOf(s); } catch (NumberFormatException ignored) { }
            }
        }
        try {
            return Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException e) {
            return jwt.getSubject();   // UUID : CurrentUser.id() refusera (401) tant que le claim n'existe pas
        }
    }

    @SuppressWarnings("unchecked")
    private Collection<GrantedAuthority> extraireRoles(Jwt jwt) {
        List<GrantedAuthority> autorites = new ArrayList<>();
        Map<String, Object> realm = jwt.getClaim("realm_access");
        if (realm != null && realm.get("roles") instanceof List<?> roles) {
            for (Object r : roles) autorites.add(new SimpleGrantedAuthority("ROLE_" + r));
        }
        return autorites;
    }
}