package com.travelmate.notification_service.consumer;

import com.travelmate.notification_service.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaiementConsumer {

    private static final Pattern REFERENCE = Pattern.compile("(PAY|RMB|FAC)-[A-Z0-9-]+");

    private final NotificationService service;

    @RabbitListener(queuesToDeclare = @Queue(name = "paiementQueue", durable = "true"))
    public void recevoirNotification(String message) {
        log.info("NOUVELLE NOTIFICATION : {}", message);

        // Format attendu : userId|texte
        String[] parties = message.split("\\|", 2);
        if (parties.length != 2 || !parties[0].matches("\\d+")) {
            log.warn("Message sans userId, non enregistré");
            return;
        }

        Matcher m = REFERENCE.matcher(parties[1]);
        String reference = m.find() ? m.group() : null;

        String titre = "Paiement";
        if (reference != null && reference.startsWith("RMB")) titre = "Remboursement";
        if (reference != null && reference.startsWith("FAC")) titre = "Facture";

        String eventId = UUID.nameUUIDFromBytes(message.getBytes(StandardCharsets.UTF_8)).toString();

        try {
            service.creerDepuisPaiement(Long.valueOf(parties[0]), titre, parties[1], reference, eventId);
        } catch (Exception e) {
            log.error("Échec d'enregistrement : {}", message, e);
        }
    }
}