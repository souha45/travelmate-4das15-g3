package com.travelmate.payment_service.dto;

import com.travelmate.payment_service.enums.MethodePaiement;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PaiementRequest(
        @NotNull Long reservationId,
        @Size(min = 3, max = 3) String devise,
        @NotNull MethodePaiement methodePaiement
) {}