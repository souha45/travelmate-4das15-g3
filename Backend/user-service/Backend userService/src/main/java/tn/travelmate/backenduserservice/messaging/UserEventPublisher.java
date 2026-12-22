package tn.travelmate.backenduserservice.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import tn.travelmate.backenduserservice.config.RabbitConfig;

@Component
public class UserEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(UserEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public UserEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void utilisateurSupprime(Long userId) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitConfig.EXCHANGE,
                    "user.deleted",
                    new UserDeletedEvent(String.valueOf(userId)));
            log.info("Notification envoyée à RabbitMQ : utilisateur supprimé {}", userId);
        } catch (AmqpException e) {
            log.warn("Utilisateur supprimé {} non publié : {}", userId, e.getMessage(), e);
        }
    }
}
