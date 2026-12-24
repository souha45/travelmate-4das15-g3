package com.travelmate.hebergement.controllers;

import com.travelmate.hebergement.dtos.ChambreRequest;
import com.travelmate.hebergement.dtos.ChambreResponse;
import com.travelmate.hebergement.service.ChambreService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accommodations")
@RequiredArgsConstructor
@Tag(name = "Chambres", description = "Gestion des chambres d'hébergement (partenaires gèrent leurs hébergements, admin gère tout)")
public class ChambreController {

    private final ChambreService chambreService;

    @GetMapping("/{hebergementId}/chambres")
    @Operation(summary = "Lister les chambres d'un hébergement", description = "Récupère toutes les chambres d'un hébergement spécifique")
    public ResponseEntity<List<ChambreResponse>> getChambresByHebergement(@PathVariable Long hebergementId) {
        return ResponseEntity.ok(chambreService.getChambresByHebergement(hebergementId));
    }

    @PostMapping("/{hebergementId}/chambres")
    @Operation(summary = "Créer une chambre", description = "Ajoute une nouvelle chambre à un hébergement (propriétaire ou admin)")
    public ResponseEntity<ChambreResponse> createChambre(@PathVariable Long hebergementId, @Valid @RequestBody ChambreRequest request) {
        return ResponseEntity.ok(chambreService.createChambre(hebergementId, request));
    }

    @GetMapping("/chambres/{id}")
    @Operation(summary = "Consulter une chambre", description = "Récupère les détails d'une chambre par son ID")
    public ResponseEntity<ChambreResponse> getChambreById(@PathVariable Long id) {
        return ResponseEntity.ok(chambreService.getChambreById(id));
    }

    @PutMapping("/chambres/{id}")
    @Operation(summary = "Modifier une chambre", description = "Met à jour les informations d'une chambre (propriétaire ou admin)")
    public ResponseEntity<ChambreResponse> updateChambre(@PathVariable Long id, @Valid @RequestBody ChambreRequest request) {
        return ResponseEntity.ok(chambreService.updateChambre(id, request));
    }

    @DeleteMapping("/chambres/{id}")
    @Operation(summary = "Supprimer une chambre", description = "Supprime une chambre (propriétaire ou admin)")
    public ResponseEntity<Void> deleteChambre(@PathVariable Long id) {
        chambreService.deleteChambre(id);
        return ResponseEntity.ok().<Void>build();
    }
}