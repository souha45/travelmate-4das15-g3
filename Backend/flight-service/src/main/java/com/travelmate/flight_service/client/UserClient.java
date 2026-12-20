package com.travelmate.flight_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "USERS")
public interface UserClient {

    @GetMapping("/internal/users/{id}")
    UserIdentity trouverParId(@PathVariable("id") Long id);
}