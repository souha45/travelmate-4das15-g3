package com.travelmate.notification_service.event;

import java.util.Map;

/** Le message échangé entre les services. Même structure dans flight-service. */
public record EvenementNotification(
        String eventId,                  // identifiant unique : évite de traiter deux fois le même événement
        String type,                     // ex : RESERVATION_CONFIRMEE
        String source,                   // ex : flight-service
        Long userId,                     // le destinataire
        String referenceId,              // ex : référence de la réservation
        Map<String, String> donnees,     // détails (numéro de vol...)
        String dateEvenement) {}