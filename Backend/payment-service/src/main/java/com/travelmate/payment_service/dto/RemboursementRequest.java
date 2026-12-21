package com.travelmate.payment_service.dto;

import com.travelmate.payment_service.enums.StatutRemboursement;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;

public record RemboursementRequest(
        String paiementReference,
        @DecimalMin("0.01") BigDecimal montantInitial,
        @DecimalMin("0.0") @DecimalMax("1.0") BigDecimal tauxRetenue,
        String motif,
        StatutRemboursement statut,
        String referenceRemboursementPasserelle
) {}