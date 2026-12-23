package com.travelmate.hebergement.security;


import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.stereotype.Component;


import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;


/**
 * Transforme un jeton Keycloak déjà validé (signature, émetteur, expiration) en l'authentification
 * attendue par CurrentUser : principal = userId (Long), autorités ROLE_x et TYPE_x.
 */
@Component
public class KeycloakJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {


    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        List<GrantedAuthority> autorites = new ArrayList<>();


        // Rôles de realm Keycloak : { "realm_access": { "roles": ["PARTENAIRE", ...] } }
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        if (realmAccess != null && realmAccess.get("roles") instanceof Collection<?> roles) {
            for (Object role : roles) {
                autorites.add(new SimpleGrantedAuthority("ROLE_" + role));
            }
        }


        // Type de partenaire (HOTEL, LOUEUR_VOITURE...) : claim ajouté par le mapper Keycloak
        String type = jwt.getClaimAsString("typePartenaire");
        if (type != null && !type.isBlank()) {
            autorites.add(new SimpleGrantedAuthority("TYPE_" + type));
        }


        // Sans claim userId (ex : jeton client_credentials), le principal est un texte :
        // CurrentUser.idOrNull() renverra null et les opérations "utilisateur" seront refusées (401).
        Object principal = lireUserId(jwt);
        if (principal == null) {
            principal = jwt.getSubject();
        }
        return new UsernamePasswordAuthenticationToken(principal, jwt, autorites);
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
