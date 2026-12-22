package com.travelmate.payment_service.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

public final class CurrentUser {

    private CurrentUser() {}

    public static Long id() {
        Object userId = token().getToken().getClaim("userId");
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Claim userId absent du token");
        }
        return Long.valueOf(userId.toString());
    }

    public static boolean isAdmin() {
        return token().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_admin"));
    }

    public static void exigerProprietaireOuAdmin(Long proprietaireId) {
        if (!isAdmin() && !id().equals(proprietaireId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès refusé");
        }
    }

    private static JwtAuthenticationToken token() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwt) return jwt;
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Non authentifié");
    }
}