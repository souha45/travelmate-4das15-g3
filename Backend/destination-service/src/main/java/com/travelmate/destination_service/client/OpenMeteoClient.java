package com.travelmate.destination_service.client;

import tools.jackson.databind.JsonNode;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "open-meteo", url = "${services.openmeteo.url}")
public interface OpenMeteoClient {

    @GetMapping("/v1/forecast")
    JsonNode previsions(@RequestParam("latitude") double latitude,
                        @RequestParam("longitude") double longitude,
                        @RequestParam("current") String current,
                        @RequestParam("daily") String daily,
                        @RequestParam("forecast_days") int forecastDays,
                        @RequestParam("timezone") String timezone);
}