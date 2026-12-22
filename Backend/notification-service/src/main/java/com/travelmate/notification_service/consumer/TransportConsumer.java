package com.travelmate.notification_service.consumer;

import com.travelmate.notification_service.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
public class TransportConsumer {

    @RabbitListener(queues = RabbitMQConfig.TRANSPORT_QUEUE)
    public void recevoirNotification(String message) {
        System.out.println("===========================");
        System.out.println(" NOUVELLE NOTIFICATION ");
        System.out.println("===========================");
        System.out.println(message);
        System.out.println("===========================");
    }
}
