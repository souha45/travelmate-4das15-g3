package com.travelmate.payment_service.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

public final class CurrentUser {

    private CurrentUser() {}

    public static Long id() {
        Object claim = token().getToken().getClaim("userId");
        if (claim instanceof Number n) {
            return n.longValue();
        }
        if (claim instanceof String s) {
            try {
                return Long.valueOf(s.trim());
            } catch (NumberFormatException ignored) {
                // erreur ci-dessous
            }
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                "Claim userId absent ou invalide dans le token");
    }

    public static boolean isAdmin() {
        return token().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_admin") || a.getAuthority().equals("ROLE_ADMINISTRATEUR"));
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