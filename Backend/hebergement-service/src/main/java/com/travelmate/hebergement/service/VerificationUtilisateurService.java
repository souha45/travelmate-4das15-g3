package com.travelmate.hebergement.service;

import com.travelmate.hebergement.client.UserClient;
import com.travelmate.hebergement.client.UserIdentity;
import com.travelmate.hebergement.exception.ForbiddenException;
import com.travelmate.hebergement.exception.ResourceNotFoundException;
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
            throw new ForbiddenException("Votre compte n'est pas actif (statut : " + utilisateur.statut() + ")");
        }
        if (!utilisateur.aRole("PARTENAIRE")) {
            throw new ForbiddenException("Ce compte n'a pas le rôle PARTENAIRE");
        }
        return utilisateur;
    }

    public UserIdentity verifierVoyageurActif(Long userId) {
        UserIdentity utilisateur = recuperer(userId);
        if (!utilisateur.estActif()) {
            throw new ForbiddenException("Votre compte n'est pas actif (statut : " + utilisateur.statut() + ")");
        }
        if (!utilisateur.aRole("VOYAGEUR") && !utilisateur.aRole("ADMINISTRATEUR")) {
            throw new ForbiddenException("Ce compte n'a pas le rôle VOYAGEUR ou ADMINISTRATEUR");
        }
        return utilisateur;
    }

    private UserIdentity recuperer(Long userId) {
        try {
            return userClient.trouverParId(userId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Utilisateur introuvable avec l'id " + userId);
        }
    }
}
