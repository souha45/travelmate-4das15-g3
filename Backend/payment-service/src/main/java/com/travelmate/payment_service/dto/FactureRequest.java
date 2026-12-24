package com.travelmate.payment_service.dto;

import com.travelmate.payment_service.enums.StatutFacture;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public record FactureRequest(
        @NotNull Long reservationId,
        StatutFacture statut,
        @Valid @NotEmpty List<LigneRequest> lignes
) {
    public record LigneRequest(
            @NotBlank String designation,
            @Min(1) int quantite,
            @NotNull @DecimalMin("0.0") BigDecimal prixUnitaire
    ) {}
}