package com.travelmate.notification_service.service;

import com.travelmate.notification_service.dto.*;
import com.travelmate.notification_service.entity.Notification;
import com.travelmate.notification_service.enums.CanalNotification;
import com.travelmate.notification_service.enums.StatutNotification;
import com.travelmate.notification_service.exception.ResourceNotFoundException;
import com.travelmate.notification_service.repository.NotificationRepository;
import com.travelmate.notification_service.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository repository;

    // ---------- Administrateur ----------

    /** Envoi manuel. Plus tard, les événements des autres services passeront par la même logique. */
    @Transactional
    public NotificationResponse creer(NotificationRequest request) {
        Notification n = new Notification();
        n.setUserId(request.userId());
        n.setType(request.type());
        n.setTitre(request.titre().trim());
        n.setMessage(request.message().trim());
        n.setReferenceId(request.referenceId() == null ? null : request.referenceId().trim());
        n.setSourceService("admin");

        CanalNotification canal = request.canal() != null ? request.canal() : CanalNotification.IN_APP;
        n.setCanal(canal);
        if (canal == CanalNotification.IN_APP) {
            n.setStatut(StatutNotification.ENVOYEE);          // visible dans l'application dès maintenant
            n.setDateEnvoi(LocalDateTime.now());
        } else {
            n.setStatut(StatutNotification.EN_ATTENTE);       // sera envoyé quand l'envoi d'email sera développé
        }
        return versReponse(repository.save(n));
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> lireToutes(StatutNotification statut) {
        List<Notification> liste = (statut == null)
                ? repository.findAllByOrderByDateCreationDesc()
                : repository.findByStatutOrderByDateCreationDesc(statut);
        return liste.stream().map(this::versReponse).toList();
    }

    // ---------- Utilisateur connecté : uniquement SES notifications ----------

    @Transactional(readOnly = true)
    public List<NotificationResponse> lireMesNotifications(Boolean lue) {
        Long moi = CurrentUser.id();
        List<Notification> liste = (lue == null)
                ? repository.findByUserIdOrderByDateCreationDesc(moi)
                : repository.findByUserIdAndLueOrderByDateCreationDesc(moi, lue);
        return liste.stream().map(this::versReponse).toList();
    }

    @Transactional(readOnly = true)
    public CompteurResponse compterNonLues() {
        return new CompteurResponse(repository.countByUserIdAndLueFalse(CurrentUser.id()));
    }

    @Transactional(readOnly = true)
    public NotificationResponse lireParId(Long id) {
        return versReponse(trouverMienne(id));
    }

    @Transactional
    public NotificationResponse marquerLue(Long id) {
        Notification n = trouverMienne(id);
        if (!n.isLue()) {                       // idempotent : on ne change pas la date de première lecture
            n.setLue(true);
            n.setDateLecture(LocalDateTime.now());
            n = repository.save(n);
        }
        return versReponse(n);
    }

    @Transactional
    public MarquageResponse marquerToutesLues() {
        return new MarquageResponse(repository.marquerToutesLues(CurrentUser.id(), LocalDateTime.now()));
    }

    @Transactional
    public void supprimer(Long id) {
        repository.delete(trouverMienne(id));
    }

    // ---------- Méthodes privées ----------

    /** 404 aussi si la notification existe mais appartient à un autre : on ne révèle pas son existence. */
    private Notification trouverMienne(Long id) {
        return repository.findByIdAndUserId(id, CurrentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException("Notification introuvable avec l'id " + id));
    }

    private NotificationResponse versReponse(Notification n) {
        return new NotificationResponse(n.getId(), n.getUserId(), n.getType(), n.getTitre(), n.getMessage(),
                n.getCanal(), n.getStatut(), n.isLue(), n.getSourceService(), n.getReferenceId(),
                n.getDateCreation(), n.getDateEnvoi(), n.getDateLecture());
    }
}