package com.travelmate.flight_service.service;

import com.travelmate.flight_service.client.UserClient;
import com.travelmate.flight_service.client.UserIdentity;
import com.travelmate.flight_service.exception.BusinessException;
import com.travelmate.flight_service.exception.ResourceNotFoundException;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Pose des questions à user-service (appel synchrone avec OpenFeign). */
@Service
@RequiredArgsConstructor
public class VerificationUtilisateurService {

    private final UserClient userClient;

    /** Le compte doit exister, être ACTIF et avoir le rôle PARTENAIRE. */
    public UserIdentity verifierPartenaireActif(Long userId) {
        UserIdentity utilisateur = recuperer(userId);
        if (!utilisateur.estActif()) {
            throw new BusinessException("Votre compte n'est pas actif (statut : " + utilisateur.statut() + ")");
        }
        if (!utilisateur.aRole("PARTENAIRE")) {
            throw new BusinessException("Ce compte n'a pas le rôle PARTENAIRE");
        }
        return utilisateur;
    }

    private UserIdentity recuperer(Long userId) {
        try {
            return userClient.trouverParId(userId);
        } catch (FeignException.NotFound e) {
            // user-service a répondu 404 : cet utilisateur n'existe pas
            throw new ResourceNotFoundException("Utilisateur introuvable avec l'id " + userId);
        }
    }
}