package com.travelmate.notification_service.messaging;

import com.travelmate.notification_service.config.RabbitMQConfig;
import com.travelmate.notification_service.event.EvenementNotification;
import com.travelmate.notification_service.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class ReviewPostedListener {

    private final NotificationService service;

    @RabbitListener(queues = RabbitMQConfig.QUEUE_REVIEW_POSTED)
    public void recevoirNotification(ReviewPostedEvent e) {
        service.creerDepuisEvenement(new EvenementNotification(
                "review-posted-" + e.avisId(),              // eventId : évite les doublons
                "AVIS_PUBLIE",                              // type
                "destination-service",                      // source
                Long.valueOf(e.utilisateurId()),            // destinataire
                e.avisId(),                                 // referenceId
                Map.of("note", String.valueOf(e.note())),   // données
                e.publieLe()));                             // dateEvenement
    }
}