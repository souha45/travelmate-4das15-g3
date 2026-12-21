package com.travelmate.payment_service.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

public final class CurrentUser {
    private CurrentUser() {}

    private static Authentication auth() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    public static Long id() {
        Authentication a = auth();
        if (a == null || !(a.getPrincipal() instanceof Long id)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Jeton absent ou invalide");
        }
        return id;
    }

    public static boolean isAdmin() {
        Authentication a = auth();
        return a != null && a.getAuthorities().stream()
                .anyMatch(x -> x.getAuthority().equals("ROLE_ADMINISTRATEUR"));
    }

    public static void exigerProprietaireOuAdmin(Long proprietaireId) {
        if (!isAdmin() && !id().equals(proprietaireId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Cette ressource ne vous appartient pas");
        }
    }
}