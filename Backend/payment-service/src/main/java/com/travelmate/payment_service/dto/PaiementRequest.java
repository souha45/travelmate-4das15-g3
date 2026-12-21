package com.travelmate.payment_service.dto;

import com.travelmate.payment_service.enums.MethodePaiement;
import com.travelmate.payment_service.enums.TypeReservation;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record PaiementRequest(
        @NotNull TypeReservation typeReservation,
        @NotNull @DecimalMin("0.01") BigDecimal montant,
        @Size(min = 3, max = 3) String devise,
        MethodePaiement methodePaiement
) {}