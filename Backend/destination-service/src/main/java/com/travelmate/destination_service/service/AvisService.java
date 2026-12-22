package com.travelmate.destination_service.service;

import com.travelmate.destination_service.client.UtilisateurClient;
import com.travelmate.destination_service.dto.AvisRequest;
import com.travelmate.destination_service.dto.UtilisateurIdentite;
import com.travelmate.destination_service.exception.ApiException;
import com.travelmate.destination_service.messaging.EvenementPublisher;
import com.travelmate.destination_service.model.Activite;
import com.travelmate.destination_service.model.Avis;
import com.travelmate.destination_service.repository.ActiviteRepository;
import com.travelmate.destination_service.repository.AvisRepository;
import com.travelmate.destination_service.security.Utilisateur;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class AvisService {

    private final AvisRepository avisRepository;
    private final ActiviteRepository activiteRepository;
    private final UtilisateurClient utilisateurClient;        // synchrone : OpenFeign
    private final EvenementPublisher evenementPublisher;      // asynchrone : RabbitMQ

    public Page<Avis> lister(String activiteId, Pageable pageable) {
        trouverActivite(activiteId);
        return avisRepository.findByActiviteId(activiteId, pageable);
    }

    public Avis ajouter(String activiteId, Utilisateur utilisateur, AvisRequest r) {
        trouverActivite(activiteId);
        if (avisRepository.existsByUtilisateurIdAndActiviteId(utilisateur.id(), activiteId)) {
            throw new ApiException(HttpStatus.CONFLICT, "Vous avez déjà noté cette activité.");
        }
        String nomAuteur = recupererNomAuteur(utilisateur.id());   // appel Feign vers USERS

        Avis avis = Avis.builder()
                .activiteId(activiteId)
                .utilisateurId(utilisateur.id())
                .nomUtilisateur(nomAuteur)
                .note(r.note())
                .commentaire(r.commentaire())
                .build();
        Avis enregistre = avisRepository.save(avis);
        recalculer(activiteId);
        evenementPublisher.avisPublie(enregistre);                 // événement ReviewPosted
        return enregistre;
    }

    public Avis modifier(String avisId, Utilisateur utilisateur, AvisRequest r) {
        Avis avis = trouverAvis(avisId);
        if (!avis.getUtilisateurId().equals(utilisateur.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Vous ne pouvez modifier que votre propre avis.");
        }
        avis.setNote(r.note());
        avis.setCommentaire(r.commentaire());
        Avis enregistre = avisRepository.save(avis);
        recalculer(avis.getActiviteId());
        return enregistre;
    }

    public void supprimer(String avisId, Utilisateur utilisateur) {
        Avis avis = trouverAvis(avisId);
        if (!avis.getUtilisateurId().equals(utilisateur.id()) && !utilisateur.estAdmin()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Vous ne pouvez pas supprimer cet avis.");
        }
        avisRepository.delete(avis);
        recalculer(avis.getActiviteId());
    }

    /** Réaction à l'événement UserDeleted : anonymise les avis de l'utilisateur et recalcule les notes. */
    public void anonymiserAvisDe(String utilisateurId) {
        List<Avis> avis = avisRepository.findAllByUtilisateurId(utilisateurId);
        Set<String> activites = new HashSet<>();
        for (Avis a : avis) {
            // valeur unique par avis : l'index unique (utilisateurId, activiteId) interdit un même texte pour tous
            a.setUtilisateurId("supprime-" + a.getId());
            a.setNomUtilisateur("Utilisateur supprimé");
            activites.add(a.getActiviteId());
        }
        avisRepository.saveAll(avis);
        for (String activiteId : activites) {
            try {
                recalculer(activiteId);
            } catch (ApiException e) {
                log.warn("Recalcul ignoré pour l'activité {} : {}", activiteId, e.getMessage());
            }
        }
    }

    /** Demande à user-service le nom de l'auteur (OpenFeign, service trouvé par son nom Eureka). */
    private String recupererNomAuteur(String utilisateurId) {
        try {
            UtilisateurIdentite u = utilisateurClient.identite(Long.valueOf(utilisateurId));
            String nom = ((u.prenom() == null ? "" : u.prenom()) + " "
                    + (u.nom() == null ? "" : u.nom())).trim();
            return nom.isEmpty() ? "Voyageur" : nom;
        } catch (FeignException.NotFound e) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Utilisateur introuvable.");
        } catch (NumberFormatException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Identifiant utilisateur invalide.");
        }
    }

    /** Recalcule la note moyenne et le nombre d'avis de l'activité. */
    private void recalculer(String activiteId) {
        Activite activite = trouverActivite(activiteId);
        List<Avis> avis = avisRepository.findAllByActiviteId(activiteId);
        double moyenne = avis.stream().mapToInt(Avis::getNote).average().orElse(0);
        activite.setNote(Math.round(moyenne * 10.0) / 10.0);
        activite.setNombreAvis(avis.size());
        activiteRepository.save(activite);
    }

    private Activite trouverActivite(String id) {
        return activiteRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Activité introuvable."));
    }

    private Avis trouverAvis(String id) {
        return avisRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Avis introuvable."));
    }
}