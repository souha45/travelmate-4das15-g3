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
        return (a != null && a.getPrincipal() instanceof Long id) ? id : null;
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

    /** Vérifie si l'utilisateur est le propriétaire de l'hébergement (partenaire). */
    public static boolean estProprietaireHebergement(Long partenaireId) {
        return id().equals(partenaireId);
    }


    /**
     * Un partenaire COMPAGNIE_AERIENNE ou LOUEUR_VOITURE ne doit pas créer d'hébergement.
     * Si le token ne contient pas le type (user-service pas encore modifié), on n'empêche rien.
     */
    public static void exigerTypeHotel() {
        Authentication a = auth();
        boolean typeConnu = a != null && a.getAuthorities().stream()
                .anyMatch(x -> x.getAuthority().startsWith("TYPE_"));
        if (typeConnu && !aAutorite("TYPE_HOTEL")) {
            throw new ForbiddenException("Seul un partenaire de type HOTEL peut gérer des hébergements");
        }
    }
}

