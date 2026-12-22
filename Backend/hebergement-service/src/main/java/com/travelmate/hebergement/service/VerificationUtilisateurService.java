package com.travelmate.hebergement.service;

import com.travelmate.hebergement.client.UserClient;
import com.travelmate.hebergement.client.UserIdentity;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class VerificationUtilisateurService {

    private final UserClient userClient;

    public UserIdentity verifierPartenaireActif(Long userId) {
        UserIdentity utilisateur = recuperer(userId);
        if (!utilisateur.estActif()) {
            throw new RuntimeException("Votre compte n'est pas actif (statut : " + utilisateur.statut() + ")");
        }
        if (!utilisateur.aRole("PARTENAIRE")) {
            throw new RuntimeException("Ce compte n'a pas le rôle PARTENAIRE");
        }
        return utilisateur;
    }

    private UserIdentity recuperer(Long userId) {
        try {
            return userClient.trouverParId(userId);
        } catch (FeignException.NotFound e) {
            throw new RuntimeException("Utilisateur introuvable avec l'id " + userId);
        }
    }
}
