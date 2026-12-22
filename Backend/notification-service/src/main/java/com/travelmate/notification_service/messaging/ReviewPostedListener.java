package com.travelmate.notification_service.messaging;

import com.travelmate.notification_service.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ReviewPostedListener {

    @RabbitListener(queues = RabbitMQConfig.QUEUE_REVIEW_POSTED)
    public void recevoirNotification(ReviewPostedEvent e) {
        System.out.println("===========================");
        System.out.println(" NOUVELLE NOTIFICATION ");
        System.out.println("===========================");
        System.out.println(e.nomUtilisateur() + " a laissé un avis (" + e.note() + "/5) sur l'activité " + e.activiteId());
        System.out.println("===========================");
    }
}

