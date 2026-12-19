package com.travelmate.notification_service.dto;

import com.travelmate.notification_service.enums.CanalNotification;
import com.travelmate.notification_service.enums.TypeNotification;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Envoi manuel d'une notification à un utilisateur (administrateur)")
public record NotificationRequest(

        @Schema(example = "3", description = "Id du destinataire (user-service)")
        @NotNull(message = "Le destinataire est obligatoire")
        Long userId,

        @Schema(example = "INFORMATION")
        @NotNull(message = "Le type est obligatoire")
        TypeNotification type,

        @Schema(example = "Bienvenue sur TravelMate")
        @NotBlank(message = "Le titre est obligatoire")
        @Size(max = 150, message = "Le titre ne doit pas dépasser 150 caractères")
        String titre,

        @Schema(example = "Votre compte est prêt, bon voyage !")
        @NotBlank(message = "Le message est obligatoire")
        @Size(max = 1000, message = "Le message ne doit pas dépasser 1000 caractères")
        String message,

        @Schema(example = "IN_APP", description = "Optionnel, IN_APP par défaut")
        CanalNotification canal,

        @Schema(example = "RES-20261130-AB12CD", description = "Optionnel : élément concerné")
        @Size(max = 100, message = "La référence ne doit pas dépasser 100 caractères")
        String referenceId) {
}