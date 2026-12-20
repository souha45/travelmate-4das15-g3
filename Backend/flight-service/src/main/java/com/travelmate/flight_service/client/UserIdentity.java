package com.travelmate.flight_service.client;

import java.util.List;

/** Copie de la réponse de user-service. Les noms doivent être identiques à ceux du JSON. */
public record UserIdentity(Long id, String email, String statut, List<String> roles) {

    public boolean estActif() {
        return "ACTIF".equals(statut);
    }

    public boolean aRole(String role) {
        return roles != null && roles.contains(role);
    }
}