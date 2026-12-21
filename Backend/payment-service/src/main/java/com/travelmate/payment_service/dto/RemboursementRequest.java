package com.travelmate.payment_service.dto;

import com.travelmate.payment_service.enums.MethodePaiement;
import com.travelmate.payment_service.enums.StatutPaiement;
import com.travelmate.payment_service.enums.TypeReservation;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record RemboursementRequest(
        // Infos du paiement
        @NotNull TypeReservation typeReservation,
        @NotNull @DecimalMin("0.01") BigDecimal montant,
        @Size(min = 3, max = 3) String devise,
        MethodePaiement methodePaiement,
        // Infos du remboursement
        @DecimalMin("0.0") @DecimalMax("1.0") BigDecimal tauxRetenue,
        String motif,
        StatutPaiement statut
) {}