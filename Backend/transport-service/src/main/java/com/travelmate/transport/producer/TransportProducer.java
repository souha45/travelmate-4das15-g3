package com.travelmate.transport.producer;

import com.travelmate.transport.entity.ReservationTransport;
import com.travelmate.transport.event.EvenementNotification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransportProducer {

    public static final String TRANSPORT_QUEUE = "transportQueue";

    private final RabbitTemplate rabbitTemplate;

    public void notifierReservationCreee(ReservationTransport r) {
        EvenementNotification evenement = new EvenementNotification(
                UUID.randomUUID().toString(),
                r.getUserId(),
                "RESERVATION_CREEE",
                "transport-service",
                r.getId(),
                Map.of());
        try {
            rabbitTemplate.convertAndSend(TRANSPORT_QUEUE, evenement);
            log.info("Événement envoyé à RabbitMQ : {}", evenement);
        } catch (AmqpException e) {
            // la réservation reste enregistrée même si RabbitMQ est indisponible
            log.error("Envoi impossible pour la réservation {}", r.getId(), e);
        }
    }
}
