package com.travelmate.payment_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient(name = "flight-service")
public interface ReservationVolClient {

    @GetMapping("/api/reservations")
    List<ReservationVolDto> lister(@RequestParam("statut") String statut);

    @PutMapping("/api/reservations/{id}/confirmer")
    ReservationVolDto confirmer(@PathVariable("id") Long id, @RequestBody ConfirmationVolRequest request);
}