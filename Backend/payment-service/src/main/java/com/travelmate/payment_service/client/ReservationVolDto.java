package com.travelmate.payment_service.client;

import java.math.BigDecimal;

public record ReservationVolDto(
        Long id,
        String reference,
        Long userId,
        String statutReservation,
        BigDecimal montantTotal
) {}