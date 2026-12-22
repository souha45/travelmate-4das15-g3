package com.travelmate.destination_service.messaging;

import com.travelmate.destination_service.config.RabbitConfig;
import com.travelmate.destination_service.model.Avis;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
@Slf4j
public class EvenementPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void avisPublie(Avis avis) {
        ReviewPostedEvent event = new ReviewPostedEvent(
                avis.getId(), avis.getActiviteId(), avis.getUtilisateurId(),
                avis.getNomUtilisateur(), avis.getNote(), Instant.now().toString());
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.RK_REVIEW_POSTED, event);
            log.info("Notification envoyée à RabbitMQ : ReviewPosted (avis {})", avis.getId());
        } catch (AmqpException e) {
            log.warn("ReviewPosted non publié (RabbitMQ indisponible) : {}", e.getMessage());
        }
    }
}