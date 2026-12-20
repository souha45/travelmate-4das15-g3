package com.travelmate.notification_service.entity;

import com.travelmate.notification_service.enums.CanalNotification;
import com.travelmate.notification_service.enums.StatutNotification;
import com.travelmate.notification_service.enums.TypeNotification;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "notification", indexes = @Index(name = "idx_notification_user", columnList = "user_id"))
@Getter @Setter @NoArgsConstructor
public class Notification {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;               // destinataire : référence vers user-service (pas de clé étrangère)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private TypeNotification type;

    @Column(nullable = false, length = 150)
    private String titre;

    @Column(nullable = false, length = 1000)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private CanalNotification canal = CanalNotification.IN_APP;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private StatutNotification statut = StatutNotification.EN_ATTENTE;

    @Column(nullable = false)
    private boolean lue = false;

    @Column(name = "source_service", length = 50)
    private String sourceService;      // ex : flight-service

    @Column(name = "reference_id", length = 100)
    private String referenceId;        // ex : référence de la réservation

    // Évitera plus tard d'envoyer deux fois le même événement (plusieurs NULL autorisés par MySQL)
    @Column(name = "event_id", unique = true, length = 64)
    private String eventId;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @Column(name = "date_envoi")
    private LocalDateTime dateEnvoi;

    @Column(name = "date_lecture")
    private LocalDateTime dateLecture;

    @PrePersist
    void avantCreation() {
        dateCreation = LocalDateTime.now();
    }
}