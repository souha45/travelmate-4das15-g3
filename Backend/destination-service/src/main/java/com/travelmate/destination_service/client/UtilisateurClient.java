package com.travelmate.destination_service.client;

import com.travelmate.destination_service.dto.UtilisateurIdentite;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "USERS", configuration = UtilisateurFeignConfig.class)
public interface UtilisateurClient {

    @GetMapping("/users/{id}")
    UtilisateurIdentite identite(@PathVariable("id") Long id);
}