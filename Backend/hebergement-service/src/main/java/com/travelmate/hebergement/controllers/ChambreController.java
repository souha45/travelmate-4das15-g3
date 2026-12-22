package com.travelmate.hebergement.controllers;

import com.travelmate.hebergement.dtos.ChambreRequest;
import com.travelmate.hebergement.dtos.ChambreResponse;
import com.travelmate.hebergement.service.ChambreService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accommodations")
@RequiredArgsConstructor
public class ChambreController {

    private final ChambreService chambreService;

    // 1. Lire toutes les chambres d'un hébergement
    @GetMapping("/{hebergementId}/chambres")
    public ResponseEntity<List<ChambreResponse>> getChambresByHebergement(@PathVariable Long hebergementId) {
        try {
            return ResponseEntity.ok(chambreService.getChambresByHebergement(hebergementId));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // 2. Créer une chambre pour un hébergement spécifique
    @PostMapping("/{hebergementId}/chambres")
    public ResponseEntity<ChambreResponse> createChambre(@PathVariable Long hebergementId, @Valid @RequestBody ChambreRequest request) {
        try {
            return ResponseEntity.ok(chambreService.createChambre(hebergementId, request));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // 3. Lire une chambre spécifique (Route dédiée pour éviter les conflits)
    @GetMapping("/chambres/{id}")
    public ResponseEntity<ChambreResponse> getChambreById(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(chambreService.getChambreById(id));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // 4. Mettre à jour une chambre
    @PutMapping("/chambres/{id}")
    public ResponseEntity<ChambreResponse> updateChambre(@PathVariable Long id, @Valid @RequestBody ChambreRequest request) {
        try {
            return ResponseEntity.ok(chambreService.updateChambre(id, request));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // 5. Supprimer une chambre
    @DeleteMapping("/chambres/{id}")
    public ResponseEntity<Void> deleteChambre(@PathVariable Long id) {
        try {
            chambreService.deleteChambre(id);
            return ResponseEntity.ok().<Void>build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
}