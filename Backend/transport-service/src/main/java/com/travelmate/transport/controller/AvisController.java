package com.travelmate.transport.controller;

import com.travelmate.transport.entity.Avis;
import com.travelmate.transport.security.CurrentUser;
import com.travelmate.transport.service.AvisService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/transports/avis")
@RequiredArgsConstructor
public class AvisController {

    private final AvisService avisService;

    @GetMapping
    public List<Avis> getAllAvis() {
        return avisService.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Avis> getAvisById(@PathVariable String id) {
        return avisService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{vehiculeId}")
    @PreAuthorize("hasRole('VOYAGEUR')")
    public Avis createAvis(@PathVariable String vehiculeId,
                           @RequestBody Avis avis) {
        avis.setId(null);
        avis.setVehiculeId(vehiculeId);
        avis.setUserId(CurrentUser.id());   // l'auteur vient du token
        return avisService.save(avis);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('VOYAGEUR','ADMINISTRATEUR')")
    public ResponseEntity<Avis> updateAvis(@PathVariable String id,
                                           @RequestBody Avis avisDetails) {
        Optional<Avis> existing = avisService.findById(id);
        if (existing.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        CurrentUser.requireOwnerOrAdmin(existing.get().getUserId());
        avisDetails.setUserId(existing.get().getUserId());
        return avisService.update(id, avisDetails)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('VOYAGEUR','ADMINISTRATEUR')")
    public ResponseEntity<Void> deleteAvis(@PathVariable String id) {
        Optional<Avis> existing = avisService.findById(id);
        if (existing.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        CurrentUser.requireOwnerOrAdmin(existing.get().getUserId());
        return avisService.deleteById(id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}