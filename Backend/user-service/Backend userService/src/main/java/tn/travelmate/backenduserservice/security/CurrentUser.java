package tn.travelmate.backenduserservice.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import tn.travelmate.backenduserservice.exception.ApiException;

public final class CurrentUser {
    private CurrentUser() {}

    public static Long id() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !(a.getPrincipal() instanceof Jwt jwt)) {
            throw ApiException.unauthorized("Jeton absent ou invalide");
        }
        // Keycloak met l'identifiant dans le claim "sub"
        return Long.valueOf(jwt.getSubject());
    }

    public static boolean isAdmin() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.getAuthorities().stream()
                .anyMatch(x -> x.getAuthority().equals("ROLE_ADMINISTRATEUR"));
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