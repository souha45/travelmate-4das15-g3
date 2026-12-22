package com.travelmate.hebergement.controllers;

import com.travelmate.hebergement.dtos.EquipementResponse;
import com.travelmate.hebergement.dtos.HebergementResponse;
import com.travelmate.hebergement.service.HebergementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/accommodations")
@RequiredArgsConstructor
public class HebergementController {

    private final HebergementService hebergementService;

    // 1. LIRE TOUT (renvoie une liste de DTO Response)
    @GetMapping
    public List<HebergementResponse> getAll() {
        return hebergementService.getAll();
    }

    // 1.5. LIRE MES HÉBERGEMENTS (partenaire connecté)
    @GetMapping("/moi")
    public List<HebergementResponse> getMesHebergements() {
        return hebergementService.getMesHebergements();
    }

    // 2. CRÉER (reçoit un DTO Request, renvoie un DTO Response)
    @PostMapping
    public HebergementResponse create(@Valid @RequestBody com.travelmate.hebergement.dtos.HebergementRequest request) {
        return hebergementService.create(request);
    }

    // 3. LIRE UN SEUL (renvoie un DTO Response)
    @GetMapping("/{id}")
    public ResponseEntity<HebergementResponse> getById(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(hebergementService.getById(id));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // 4. METTRE À JOUR
    @PutMapping("/{id}")
    public ResponseEntity<HebergementResponse> update(@PathVariable Long id, @Valid @RequestBody com.travelmate.hebergement.dtos.HebergementRequest request) {
        try {
            return ResponseEntity.ok(hebergementService.update(id, request));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // 5. SUPPRIMER
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        try {
            hebergementService.delete(id);
            return ResponseEntity.ok().<Void>build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // 6. Ajouter un équipement à un hébergement
    @PostMapping("/{hebergementId}/equipements/{equipementId}")
    public ResponseEntity<HebergementResponse> addEquipement(@PathVariable Long hebergementId, @PathVariable Long equipementId) {
        try {
            return ResponseEntity.ok(hebergementService.addEquipement(hebergementId, equipementId));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // 7. Retirer un équipement d'un hébergement
    @DeleteMapping("/{hebergementId}/equipements/{equipementId}")
    public ResponseEntity<HebergementResponse> removeEquipement(@PathVariable Long hebergementId, @PathVariable Long equipementId) {
        try {
            return ResponseEntity.ok(hebergementService.removeEquipement(hebergementId, equipementId));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // 8. Lister les équipements d'un hébergement
    @GetMapping("/{hebergementId}/equipements")
    public ResponseEntity<Set<EquipementResponse>> getEquipements(@PathVariable Long hebergementId) {
        try {
            return ResponseEntity.ok(hebergementService.getEquipements(hebergementId));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
}