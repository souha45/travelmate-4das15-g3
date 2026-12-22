package com.travelmate.notification_service.consumer;

import com.travelmate.notification_service.config.RabbitMQConfig;
import com.travelmate.notification_service.event.EvenementNotification;
import com.travelmate.notification_service.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class EvenementConsumer {

    private final NotificationService notificationService;

    /** Spring surveille la queue et appelle cette méthode à chaque message reçu. */
    @RabbitListener(queues = RabbitMQConfig.QUEUE_NOTIFICATIONS)
    public void recevoir(EvenementNotification evenement) {
        log.info("Événement reçu : {} pour l'utilisateur {}", evenement.type(), evenement.userId());
        notificationService.creerDepuisEvenement(evenement);
    }
}