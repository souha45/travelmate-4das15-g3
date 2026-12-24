package com.travelmate.hebergement.controllers;

import com.travelmate.hebergement.dtos.EquipementRequest;
import com.travelmate.hebergement.dtos.EquipementResponse;
import com.travelmate.hebergement.entities.Equipement;
import com.travelmate.hebergement.repositories.EquipementRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/accommodations/equipements")
@Tag(name = "Équipements", description = "Gestion des équipements disponibles (admin uniquement)")
public class EquipementController {

    @Autowired
    private EquipementRepository repository;

    @GetMapping
    @Operation(summary = "Lister tous les équipements", description = "Récupère la liste de tous les équipements disponibles")
    public List<EquipementResponse> getAll() {
        return repository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @PostMapping
    @Operation(summary = "Créer un équipement", description = "Ajoute un nouvel équipement (admin uniquement)")
    public EquipementResponse create(@Valid @RequestBody EquipementRequest request) {
        Equipement equipement = new Equipement();
        equipement.setNom(request.getNom());
        equipement.setIcone(request.getIcone());
        Equipement saved = repository.save(equipement);
        return toResponse(saved);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un équipement", description = "Récupère les détails d'un équipement par son ID")
    public ResponseEntity<EquipementResponse> getById(@PathVariable Long id) {
        return repository.findById(id)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un équipement", description = "Met à jour le nom et l'icône d'un équipement (admin uniquement)")
    public ResponseEntity<EquipementResponse> update(@PathVariable Long id, @Valid @RequestBody EquipementRequest request) {
        return repository.findById(id).map(existing -> {
            existing.setNom(request.getNom());
            existing.setIcone(request.getIcone());
            Equipement saved = repository.save(existing);
            return ResponseEntity.ok(toResponse(saved));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un équipement", description = "Supprime un équipement (admin uniquement)")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (repository.existsById(id)) {
            repository.deleteById(id);
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.notFound().build();
    }

    private EquipementResponse toResponse(Equipement equipement) {
        EquipementResponse response = new EquipementResponse();
        response.setId(equipement.getId());
        response.setNom(equipement.getNom());
        response.setIcone(equipement.getIcone());
        return response;
    }
}
