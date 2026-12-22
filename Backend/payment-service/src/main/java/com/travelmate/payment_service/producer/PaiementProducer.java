package com.travelmate.payment_service.producer;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class PaiementProducer {

    private final RabbitTemplate rabbitTemplate;

    public PaiementProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerNotification(String message) {
        rabbitTemplate.convertAndSend("paiementQueue", message);
        System.out.println("Notification envoyée à RabbitMQ : " + message);
    }
}