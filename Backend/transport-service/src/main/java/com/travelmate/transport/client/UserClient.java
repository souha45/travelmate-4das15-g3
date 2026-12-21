package com.travelmate.transport.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "USERS")
public interface UserClient {

    @GetMapping("/internal/users/{id}")
    com.travelmate.transport_service.client.UserIdentity trouverParId(@PathVariable("id") Long id);
}