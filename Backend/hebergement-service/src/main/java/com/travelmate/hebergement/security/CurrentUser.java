package com.travelmate.hebergement.security;

import com.travelmate.hebergement.exception.ForbiddenException;
import com.travelmate.hebergement.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentUser {

    private CurrentUser() {}

    private static Authentication auth() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    /** Id de l'utilisateur, ou null s'il est anonyme (pour les endpoints publics). */
    public static Long idOrNull() {
        Authentication a = auth();
        if (a == null || !a.isAuthenticated() || a.getPrincipal() instanceof String) {
            return null;
        }
        try {
            return Long.parseLong(a.getPrincipal().toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static Long id() {
        Long id = idOrNull();
        if (id == null) throw new UnauthorizedException("Authentification requise");
        return id;
    }

    private static boolean aAutorite(String autorite) {
        Authentication a = auth();
        return a != null && a.getAuthorities().stream().anyMatch(x -> x.getAuthority().equals(autorite));
    }

    public static boolean isAdmin()      { return aAutorite("ROLE_ADMINISTRATEUR"); }
    public static boolean isPartenaire() { return aAutorite("ROLE_PARTENAIRE"); }
    public static boolean isVoyageur()   { return aAutorite("ROLE_VOYAGEUR"); }

    /** Autorise le propriétaire (partenaire de l'hébergement) ou un admin. */
    public static void exigerProprietaireOuAdmin(Long proprietaireId) {
        if (!isAdmin() && !id().equals(proprietaireId)) {
            throw new ForbiddenException("Cette ressource ne vous appartient pas");
        }
    }
}