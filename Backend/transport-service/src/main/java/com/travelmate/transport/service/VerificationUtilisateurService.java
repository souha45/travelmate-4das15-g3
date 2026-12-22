package com.travelmate.transport.service;

import com.travelmate.transport.client.UserClient;
import com.travelmate.transport.client.UserIdentity;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** Pose des questions à user-service (appel synchrone avec OpenFeign). */
@Service
@RequiredArgsConstructor
public class VerificationUtilisateurService {

    private final UserClient userClient;

    /** Le compte doit exister, être ACTIF et avoir le rôle PARTENAIRE. */
    public UserIdentity verifierPartenaireActif(Long userId) {
        UserIdentity utilisateur = recuperer(userId);
        if (!utilisateur.estActif()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Votre compte n'est pas actif (statut : " + utilisateur.statut() + ")");
        }
        if (!utilisateur.aRole("PARTENAIRE")) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Ce compte n'a pas le rôle PARTENAIRE");
        }
        return utilisateur;
    }

    public UserIdentity recuperer(Long userId) {
        try {
            return userClient.trouverParId(userId);
        } catch (FeignException.NotFound e) {
            // user-service a répondu 404 : cet utilisateur n'existe pas
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Utilisateur introuvable avec l'id " + userId);
        }
    }
}
