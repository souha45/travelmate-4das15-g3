package tn.travelmate.backenduserservice.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import tn.travelmate.backenduserservice.exception.ApiException;

import java.util.Collection;
import java.util.Map;

public final class CurrentUser {
    private CurrentUser() {}

    private static Jwt jwt() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a != null) {
            if (a.getPrincipal() instanceof Jwt j) return j;     // convertisseur par défaut
            if (a.getCredentials() instanceof Jwt j) return j;   // convertisseur personnalisé
        }
        throw ApiException.unauthorized("Jeton absent ou invalide");
    }

    /** Id numérique de user-service, fourni par le mapper "userId" de Keycloak. */
    public static Long id() {
        Object claim = jwt().getClaim("userId");
        if (claim instanceof Number n) {
            return n.longValue();
        }
        if (claim instanceof String s) {
            try {
                return Long.valueOf(s.trim());
            } catch (NumberFormatException ignored) {
                // tombe sur l'erreur ci-dessous
            }
        }
        throw ApiException.unauthorized("Jeton sans identifiant utilisateur (claim userId)");
    }

    public static boolean isAdmin() {
        Map<String, Object> realmAccess = jwt().getClaim("realm_access");
        return realmAccess != null
                && realmAccess.get("roles") instanceof Collection<?> roles
                && roles.contains("ADMINISTRATEUR");
    }

    public static void requireOwnerOrAdmin(Long userId) {
        if (!isAdmin() && !id().equals(userId)) {
            throw ApiException.forbidden("Accès interdit à ce compte");
        }
    }

    public static void requireOwner(Long userId) {
        if (!id().equals(userId)) {
            throw ApiException.forbidden("Cette action est réservée au propriétaire du compte");
        }
    }
}