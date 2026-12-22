package tn.travelmate.backenduserservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "FLIGHT-SERVICE")
public interface BookingClient {

    @GetMapping("/internal/bookings/by-user/{userId}")
    boolean hasActiveBookings(@PathVariable("userId") Long userId);
}