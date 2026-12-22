package com.travelmate.hebergement.event;

import java.util.Map;

/** Le message échangé entre les services. Même structure que flight-service. */
public record EvenementNotification(
        String eventId,                  // identifiant unique : évite de traiter deux fois le même événement
        String type,                     // ex : RESERVATION_CONFIRMEE
        String source,                   // ex : hebergement-service
        Long userId,                     // le destinataire
        String referenceId,              // ex : référence de la réservation
        Map<String, String> donnees,     // détails (nom de l'hébergement, type de chambre...)
        String dateEvenement) {}
