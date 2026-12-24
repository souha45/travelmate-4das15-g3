package com.travelmate.payment_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient(name = "flight-service")
public interface ReservationVolClient {

    @GetMapping("/api/reservations")
    List<ReservationVolDto> lister(@RequestParam("statut") String statut);

    @GetMapping("/api/reservations/{id}")
    ReservationVolDto trouver(@PathVariable("id") Long id);

    @PutMapping("/api/reservations/{id}/confirmer")
    ReservationVolDto confirmer(@PathVariable("id") Long id, @RequestBody ConfirmationVolRequest request);

    @PutMapping("/api/reservations/{id}/annuler")
    ReservationVolDto annuler(@PathVariable("id") Long id);
}