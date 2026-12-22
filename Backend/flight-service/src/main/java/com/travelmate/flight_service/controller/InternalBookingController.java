package com.travelmate.flight_service.controller;

import com.travelmate.flight_service.enums.StatutReservation;
import com.travelmate.flight_service.repository.ReservationRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/internal/bookings")
public class InternalBookingController {

    private final ReservationRepository reservationRepository;

    public InternalBookingController(ReservationRepository reservationRepository) {
        this.reservationRepository = reservationRepository;
    }

    @GetMapping("/by-user/{userId}")
    public boolean hasActiveBookings(@PathVariable Long userId) {
        return reservationRepository.existsByUserIdAndStatutReservationIn(
                userId,
                List.of(StatutReservation.EN_ATTENTE, StatutReservation.CONFIRMEE)
        );
    }
}