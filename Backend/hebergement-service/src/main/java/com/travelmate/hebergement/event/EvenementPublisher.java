package com.travelmate.hebergement.event;

import com.travelmate.hebergement.config.RabbitMQConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class EvenementPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publier(TypeEvenement type, Long userId, String referenceId, Map<String, String> donnees) {
        EvenementNotification evenement = new EvenementNotification(
                UUID.randomUUID().toString(), type.name(), "hebergement-service",
                userId, referenceId, donnees, LocalDateTime.now().toString());

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            // On attend que la base ait validé (commit) avant d'annoncer l'événement
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    envoyer(type, evenement);
                }
            });
        } else {
            envoyer(type, evenement);
        }
    }

    private void envoyer(TypeEvenement type, EvenementNotification evenement) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, type.cleRoutage(), evenement);
            log.info("Événement publié : {} (réf. {})", type, evenement.referenceId());
        } catch (AmqpException e) {
            // RabbitMQ en panne ne doit pas faire échouer une réservation déjà enregistrée
            log.warn("Événement {} non publié (RabbitMQ indisponible ?) : {}", type, e.getMessage());
        }
    }
}
