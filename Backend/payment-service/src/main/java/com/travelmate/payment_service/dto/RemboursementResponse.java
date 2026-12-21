package com.travelmate.payment_service.dto;

import com.travelmate.payment_service.enums.MethodePaiement;
import com.travelmate.payment_service.enums.StatutRemboursement;
import com.travelmate.payment_service.enums.TypeReservation;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RemboursementResponse(
        Long id,
        TypeReservation typeReservation,
        BigDecimal montant,
        String devise,
        MethodePaiement methodePaiement,
        StatutRemboursement statut,
        BigDecimal montantInitial,
        BigDecimal tauxRetenue,
        BigDecimal montantRetenu,
        BigDecimal montantRembourse,
        String motif,
        String referenceRemboursementPasserelle,
        LocalDateTime dateCreation,
        String paiementReference
) {}