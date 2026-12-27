package com.travelmate.notification_service.service;

import com.travelmate.notification_service.dto.*;
import com.travelmate.notification_service.entity.Notification;
import com.travelmate.notification_service.enums.CanalNotification;
import com.travelmate.notification_service.enums.StatutNotification;
import com.travelmate.notification_service.enums.TypeNotification;
import com.travelmate.notification_service.event.EvenementNotification;
import com.travelmate.notification_service.exception.ResourceNotFoundException;
import com.travelmate.notification_service.repository.NotificationRepository;
import com.travelmate.notification_service.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    /** Fuseau horaire explicite pour éviter les comportements dépendants de l'environnement. */
    private static final ZoneId ZONE = ZoneId.of("Europe/Paris");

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
            n.setDateEnvoi(LocalDateTime.now(ZONE));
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
            n.setDateLecture(LocalDateTime.now(ZONE));
            n = repository.save(n);
        }
        return versReponse(n);
    }

    @Transactional
    public MarquageResponse marquerToutesLues() {
        return new MarquageResponse(repository.marquerToutesLues(CurrentUser.id(), LocalDateTime.now(ZONE)));
    }

    @Transactional
    public void supprimer(Long id) {
        repository.delete(trouverMienne(id));
    }


    // ---------- Événements reçus de RabbitMQ ----------

    /** Appelée par le consommateur : crée la notification d'un événement reçu. */
    @Transactional
    public void creerDepuisEvenement(EvenementNotification evenement) {
        if (evenement.eventId() != null && repository.existsByEventId(evenement.eventId())) {
            log.info("Événement {} déjà traité : ignoré", evenement.eventId());
            return;                                   // RabbitMQ peut livrer un message deux fois
        }
        if (evenement.userId() == null) {
            log.warn("Événement sans destinataire : ignoré ({})", evenement.type());
            return;
        }
        TypeNotification type;
        try {
            type = TypeNotification.valueOf(evenement.type());
        } catch (IllegalArgumentException | NullPointerException e) {
            log.warn("Type d'événement inconnu : {}", evenement.type());
            return;
        }

        Notification n = new Notification();
        n.setUserId(evenement.userId());
        n.setType(type);
        n.setTitre(titrePour(type));
        n.setMessage(messagePour(type, evenement));
        n.setCanal(CanalNotification.IN_APP);
        n.setStatut(StatutNotification.ENVOYEE);      // visible tout de suite dans l'application
        n.setDateEnvoi(LocalDateTime.now(ZONE));
        n.setSourceService(evenement.source());
        n.setReferenceId(evenement.referenceId());
        n.setEventId(evenement.eventId());
        repository.save(n);
        log.info("Notification {} créée pour l'utilisateur {}", type, evenement.userId());
    }

    private String titrePour(TypeNotification type) {
        return switch (type) {
            case RESERVATION_CREEE -> "Réservation enregistrée";
            case RESERVATION_CONFIRMEE -> "Réservation confirmée";
            case RESERVATION_ANNULEE -> "Réservation annulée";
            case RESERVATION_EXPIREE -> "Réservation expirée";
            case VOL_ANNULE -> "Vol annulé";
            case VOL_RETARDE -> "Vol retardé";
            case COMPAGNIE_SUSPENDUE -> "Compagnie suspendue";

            // dans titrePour()
            case AVIS_PUBLIE -> "Avis publié";
            case COMPTE_VALIDE -> "Compte validé";



            default -> "Information";
        };
    }

    private String messagePour(TypeNotification type, EvenementNotification e) {
        String ref = e.referenceId() == null ? "" : e.referenceId();
        return switch (type) {
            case RESERVATION_CREEE -> "Votre réservation " + ref + " est enregistrée. Confirmez-la avant son expiration.";
            case RESERVATION_CONFIRMEE -> "Votre réservation " + ref + " est confirmée. Bon voyage !";
            case RESERVATION_ANNULEE -> "Votre réservation " + ref + " a été annulée.";
            case RESERVATION_EXPIREE -> "Votre réservation " + ref + " a expiré faute de confirmation.";
            case VOL_ANNULE -> "Le vol " + donnee(e, "numeroVol") + " de votre réservation " + ref
                    + " a été annulé par la compagnie.";
            case VOL_RETARDE -> "Le vol " + donnee(e, "numeroVol") + " de votre réservation " + ref
                    + " est retardé. Nouveau départ : " + donnee(e, "nouveauDepart");
            case COMPAGNIE_SUSPENDUE -> "Votre compagnie " + ref + " a été suspendue par l'administrateur.";

            // dans messagePour()
            case AVIS_PUBLIE -> "Votre avis (" + donnee(e, "note") + "/5) a bien été publié.";
            case COMPTE_VALIDE, INFORMATION -> donnee(e, "message");
            default -> "Vous avez une nouvelle notification.";
        };
    }

    private String donnee(EvenementNotification e, String cle) {
        return (e.donnees() == null || e.donnees().get(cle) == null) ? "-" : e.donnees().get(cle);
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

    /** Appelée par PaiementConsumer : enregistre un message reçu de payment-service. */
    @Transactional
    public void creerDepuisPaiement(Long userId, String titre, String message,
                                    String referenceId, String eventId) {
        if (repository.existsByEventId(eventId)) {
            log.info("Message déjà traité : {}", eventId);
            return;
        }
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(TypeNotification.INFORMATION);
        n.setTitre(titre);
        n.setMessage(message);
        n.setCanal(CanalNotification.IN_APP);
        n.setStatut(StatutNotification.ENVOYEE);
        n.setDateEnvoi(LocalDateTime.now(ZONE));
        n.setSourceService("payment-service");
        n.setReferenceId(referenceId);
        n.setEventId(eventId);
        repository.save(n);
        log.info("Notification enregistrée pour l'utilisateur {}", userId);
    }
}