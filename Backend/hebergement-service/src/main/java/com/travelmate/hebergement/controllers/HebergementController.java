package com.travelmate.hebergement.controllers;

import com.travelmate.hebergement.dtos.EquipementResponse;
import com.travelmate.hebergement.dtos.HebergementResponse;
import com.travelmate.hebergement.service.HebergementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/accommodations")
@RequiredArgsConstructor
@Tag(name = "Hébergements", description = "Gestion des hébergements (hôtels, appartements, auberges, etc.) par les partenaires, admin gère tout")
public class HebergementController {

    private final HebergementService hebergementService;

    @GetMapping
    @Operation(summary = "Lister tous les hébergements", description = "Récupère la liste de tous les hébergements disponibles")
    public List<HebergementResponse> getAll() {
        return hebergementService.getAll();
    }

    @GetMapping("/moi")
    @Operation(summary = "Lister mes hébergements", description = "Récupère les hébergements du partenaire connecté")
    public List<HebergementResponse> getMesHebergements() {
        return hebergementService.getMesHebergements();
    }

    @PostMapping
    @Operation(summary = "Créer un hébergement", description = "Crée un nouvel hébergement pour le partenaire connecté (type HOTEL requis)")
    public HebergementResponse create(@Valid @RequestBody com.travelmate.hebergement.dtos.HebergementRequest request) {
        return hebergementService.create(request);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un hébergement", description = "Récupère les détails d'un hébergement par son ID")
    public ResponseEntity<HebergementResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(hebergementService.getById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un hébergement", description = "Met à jour les informations d'un hébergement (propriétaire ou admin)")
    public ResponseEntity<HebergementResponse> update(@PathVariable Long id, @Valid @RequestBody com.travelmate.hebergement.dtos.HebergementRequest request) {
        return ResponseEntity.ok(hebergementService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un hébergement", description = "Supprime un hébergement (propriétaire ou admin)")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        hebergementService.delete(id);
        return ResponseEntity.ok().<Void>build();
    }

    @PostMapping("/{hebergementId}/equipements/{equipementId}")
    @Operation(summary = "Ajouter un équipement", description = "Associe un équipement à un hébergement (propriétaire ou admin)")
    public ResponseEntity<HebergementResponse> addEquipement(@PathVariable Long hebergementId, @PathVariable Long equipementId) {
        return ResponseEntity.ok(hebergementService.addEquipement(hebergementId, equipementId));
    }

    @DeleteMapping("/{hebergementId}/equipements/{equipementId}")
    @Operation(summary = "Retirer un équipement", description = "Dissocie un équipement d'un hébergement (propriétaire ou admin)")
    public ResponseEntity<HebergementResponse> removeEquipement(@PathVariable Long hebergementId, @PathVariable Long equipementId) {
        return ResponseEntity.ok(hebergementService.removeEquipement(hebergementId, equipementId));
    }

    @GetMapping("/{hebergementId}/equipements")
    @Operation(summary = "Lister les équipements", description = "Récupère la liste des équipements d'un hébergement")
    public ResponseEntity<Set<EquipementResponse>> getEquipements(@PathVariable Long hebergementId) {
        return ResponseEntity.ok(hebergementService.getEquipements(hebergementId));
    }
}