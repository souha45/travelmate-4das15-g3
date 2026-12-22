package com.travelmate.notification_service.consumer;

import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class PaiementConsumer {

    @RabbitListener(queuesToDeclare = @Queue(name = "paiementQueue", durable = "true"))
    public void recevoirNotification(String message) {
        System.out.println("===========================");
        System.out.println("   NOUVELLE NOTIFICATION   ");
        System.out.println("===========================");
        System.out.println(message);
        System.out.println("===========================");
    }
}