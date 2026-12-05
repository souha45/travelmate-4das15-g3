package com.travelmate.notification_service.dto;

import com.travelmate.notification_service.enums.CanalNotification;
import com.travelmate.notification_service.enums.StatutNotification;
import com.travelmate.notification_service.enums.TypeNotification;

import java.time.LocalDateTime;

public record NotificationResponse(
        Long id,
        Long userId,
        TypeNotification type,
        String titre,
        String message,
        CanalNotification canal,
        StatutNotification statut,
        boolean lue,
        String sourceService,
        String referenceId,
        LocalDateTime dateCreation,
        LocalDateTime dateEnvoi,
        LocalDateTime dateLecture) {
}