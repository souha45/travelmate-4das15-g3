package com.travelmate.payment_service.producer;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PaiementProducer {

    private static final Pattern REFERENCE = Pattern.compile("(PAY|RMB|FAC)-[A-Z0-9-]+");

    private final RabbitTemplate rabbitTemplate;
    private final JdbcTemplate jdbc;

    public PaiementProducer(RabbitTemplate rabbitTemplate, JdbcTemplate jdbc) {
        this.rabbitTemplate = rabbitTemplate;
        this.jdbc = jdbc;
    }

    public void envoyerNotification(String message) {
        Long userId = proprietaire(message);
        String contenu = userId == null ? message : userId + "|" + message;
        rabbitTemplate.convertAndSend("paiementQueue", contenu);
        System.out.println("Notification envoyée à RabbitMQ : " + contenu);
    }

    private Long proprietaire(String message) {
        Matcher m = REFERENCE.matcher(message);
        if (!m.find()) return null;

        String sql = switch (m.group(1)) {
            case "PAY" -> "SELECT p.utilisateur_id FROM paiement p WHERE p.reference = ?";
            case "RMB" -> """
                    SELECT p.utilisateur_id FROM remboursement r
                    JOIN paiement p ON p.id = r.paiement_id
                    WHERE r.reference_remboursement_passerelle = ?
                    """;
            default -> """
                    SELECT p.utilisateur_id FROM facture f
                    JOIN paiement p ON p.id = f.paiement_id
                    WHERE f.numero_facture = ?
                    """;
        };

        List<Long> ids = jdbc.queryForList(sql, Long.class, m.group());
        return ids.isEmpty() ? null : ids.get(0);
    }
}