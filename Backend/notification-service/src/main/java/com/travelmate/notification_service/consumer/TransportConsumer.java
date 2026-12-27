package com.travelmate.notification_service.consumer;

import com.travelmate.notification_service.event.EvenementNotification;
import com.travelmate.notification_service.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TransportConsumer {

    private final NotificationService notificationService;

    @RabbitListener(queues = "transportQueue")
    public void recevoir(EvenementNotification evenement) {
        notificationService.creerDepuisEvenement(evenement);
    }
}
