package com.travelmate.payment_service.controller;

import com.travelmate.payment_service.dto.RemboursementRequest;
import com.travelmate.payment_service.dto.RemboursementResponse;
import com.travelmate.payment_service.service.RemboursementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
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
    @PreAuthorize("hasAnyRole('user','admin')")
    public RemboursementResponse creer(@Valid @RequestBody RemboursementRequest request) {
        return service.versResponse(service.creer(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('user')")
    public RemboursementResponse modifier(@PathVariable Long id,
                                          @Valid @RequestBody RemboursementRequest request) {
        return service.versResponse(service.modifier(id, request));
    }

    @PutMapping("/{id}/valider")
    @PreAuthorize("hasRole('admin')")
    public RemboursementResponse valider(@PathVariable Long id) {
        return service.versResponse(service.valider(id));
    }

    @PutMapping("/{id}/refuser")
    @PreAuthorize("hasRole('admin')")
    public RemboursementResponse refuser(@PathVariable Long id) {
        return service.versResponse(service.refuser(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('admin')")
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }
}