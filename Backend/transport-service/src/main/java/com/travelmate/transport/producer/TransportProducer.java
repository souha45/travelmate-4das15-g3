package com.travelmate.transport.producer;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class TransportProducer {

    public static final String TRANSPORT_QUEUE = "transportQueue";

    private final RabbitTemplate rabbitTemplate;

    public TransportProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerNotification(String message) {
        rabbitTemplate.convertAndSend(TRANSPORT_QUEUE, message);
        System.out.println("Notification envoyée à RabbitMQ : " + message);
    }
}
