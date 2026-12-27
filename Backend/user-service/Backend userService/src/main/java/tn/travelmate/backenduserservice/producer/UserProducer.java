package tn.travelmate.backenduserservice.producer;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service
public class UserProducer {

    private final RabbitTemplate rabbitTemplate;

    public UserProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerNotification(Long userId, String type, String message) {
        Map<String, Object> evenement = Map.of(
                "eventId", UUID.randomUUID().toString(),
                "userId", userId,
                "type", type,
                "source", "user-service",
                "referenceId", userId.toString(),
                "donnees", Map.of("message", message)
        );
        rabbitTemplate.convertAndSend("userQueue", evenement);
        System.out.println("Notification envoyée à RabbitMQ : " + evenement);
    }
}