package com.travelmate.transport.controller;

import com.travelmate.transport.entity.Vehicule;
import com.travelmate.transport.security.CurrentUser;
import com.travelmate.transport.service.VehiculeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/transports/vehicules")
@RequiredArgsConstructor
public class VehiculeController {

    private final VehiculeService vehiculeService;

    @GetMapping
    public List<Vehicule> getAllVehicules() {
        return vehiculeService.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Vehicule> getVehiculeById(@PathVariable String id) {
        return vehiculeService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('PARTENAIRE','ADMINISTRATEUR')")
    public Vehicule createVehicule(@Valid @RequestBody Vehicule vehicule) {
        vehicule.setId(null);
        if (!CurrentUser.isAdmin()) {
            vehicule.setPartenaireId(CurrentUser.id());   // un partenaire crée toujours pour lui-même
        }
        return vehiculeService.save(vehicule);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('PARTENAIRE','ADMINISTRATEUR')")
    public ResponseEntity<Vehicule> updateVehicule(@PathVariable String id,
                                                   @Valid @RequestBody Vehicule vehiculeDetails) {
        Optional<Vehicule> existing = vehiculeService.findById(id);
        if (existing.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        CurrentUser.requireOwnerOrAdmin(existing.get().getPartenaireId());
        if (!CurrentUser.isAdmin()) {
            vehiculeDetails.setPartenaireId(existing.get().getPartenaireId());   // propriétaire non modifiable
        }
        return vehiculeService.update(id, vehiculeDetails)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('PARTENAIRE','ADMINISTRATEUR')")
    public ResponseEntity<Void> deleteVehicule(@PathVariable String id) {
        Optional<Vehicule> existing = vehiculeService.findById(id);
        if (existing.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        CurrentUser.requireOwnerOrAdmin(existing.get().getPartenaireId());
        return vehiculeService.deleteById(id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}