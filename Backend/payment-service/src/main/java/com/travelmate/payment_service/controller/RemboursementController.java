package com.travelmate.payment_service.controller;

import com.travelmate.payment_service.dto.RemboursementRequest;
import com.travelmate.payment_service.dto.RemboursementResponse;
import com.travelmate.payment_service.service.RemboursementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments/refunds")
@RequiredArgsConstructor
public class RemboursementController {

    private final RemboursementService service;

    @GetMapping
    public List<RemboursementResponse> lister(@RequestParam(required = false) Long paiementId) {
        return service.rechercher(paiementId)
                .stream()
                .map(service::versResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public RemboursementResponse getById(@PathVariable Long id) {
        return service.versResponse(service.trouver(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RemboursementResponse creer(@Valid @RequestBody RemboursementRequest request) {
        return service.versResponse(service.creer(request));
    }

    @PutMapping("/{id}")
    public RemboursementResponse modifier(@PathVariable Long id,
                                          @Valid @RequestBody RemboursementRequest request) {
        return service.versResponse(service.modifier(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }
}