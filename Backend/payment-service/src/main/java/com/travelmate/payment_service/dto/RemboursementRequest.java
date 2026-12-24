package com.travelmate.payment_service.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record RemboursementRequest(
        @NotNull Long reservationId,
        @DecimalMin("0.0") @DecimalMax("1.0") BigDecimal tauxRetenue,
        String motif
) {}