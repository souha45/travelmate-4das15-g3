package com.travelmate.hebergement.dtos;

import com.travelmate.hebergement.enums.StatutReservation;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class ReservationRequest {

    private Long userId; // Géré automatiquement depuis le JWT

    private Long paymentId;

    @NotNull(message = "La date d'arrivée est obligatoire")
    private LocalDate dateArrivee;

    @NotNull(message = "La date de départ est obligatoire")
    private LocalDate dateDepart;

    @NotNull(message = "Le nombre de personnes est obligatoire")
    @Min(value = 1, message = "Le nombre de personnes doit être au moins 1")
    private Integer nbPersonnes;

    private java.math.BigDecimal prixTotal; // Calculé automatiquement

    private StatutReservation statut;
}
