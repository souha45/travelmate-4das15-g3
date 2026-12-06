package com.travelmate.transport.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

/** Accès à l'utilisateur connecté (identifiant et rôles lus dans le jeton JWT). */
public final class CurrentUser {
    private CurrentUser() {
    }

    public static Long id() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !(a.getPrincipal() instanceof Long id)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Jeton absent ou invalide");
        }
        return id;
    }

    public static boolean hasRole(String role) {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.getAuthorities().stream()
                .anyMatch(x -> x.getAuthority().equals("ROLE_" + role));
    }

    public static boolean isAdmin() {
        return hasRole("ADMINISTRATEUR");
    }

    public static boolean isPartenaire() {
        return hasRole("PARTENAIRE");
    }

    /** Autorise le propriétaire de la ressource ou un administrateur. */
    public static void requireOwnerOrAdmin(Long userId) {
        if (!isAdmin() && !id().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès interdit à cette ressource");
        }
    }

    /** Autorise uniquement le propriétaire de la ressource. */
    public static void requireOwner(Long userId) {
        if (!id().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette action est réservée au propriétaire");
        }
    }
}