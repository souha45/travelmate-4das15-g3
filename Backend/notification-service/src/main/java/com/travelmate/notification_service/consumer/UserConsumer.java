package com.travelmate.notification_service.consumer;

import com.travelmate.notification_service.config.RabbitMQConfig;
import com.travelmate.notification_service.event.EvenementNotification;
import com.travelmate.notification_service.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserConsumer {

    private final NotificationService notificationService;

    @RabbitListener(queues = RabbitMQConfig.USER_QUEUE)
    public void recevoirNotification(EvenementNotification evenement) {
        notificationService.creerDepuisEvenement(evenement);
    }
}