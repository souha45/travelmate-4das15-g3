package com.travelmate.hebergement.client;

import java.util.List;

public record UserIdentity(Long id, String email, String statut, List<String> roles) {

    public boolean estActif() {
        return "ACTIF".equals(statut);
    }

    public boolean aRole(String role) {
        return roles != null && roles.contains(role);
    }
}