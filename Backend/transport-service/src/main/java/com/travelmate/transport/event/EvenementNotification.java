package com.travelmate.transport.event;

import java.util.Map;

public record EvenementNotification(
        String eventId,
        Long userId,
        String type,
        String source,
        String referenceId,
        Map<String, String> donnees) {}