package com.travelmate.hebergement.controllers;

import com.travelmate.hebergement.dtos.AvisRequest;
import com.travelmate.hebergement.dtos.AvisResponse;
import com.travelmate.hebergement.entities.Avis;
import com.travelmate.hebergement.repositories.AvisRepository;
import com.travelmate.hebergement.repositories.HebergementRepository;
import com.travelmate.hebergement.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/accommodations/avis")
@Tag(name = "Avis", description = "Gestion des avis sur les hébergements (voyageurs créent et modifient leurs avis, admin gère tout)")
public class AvisController {

    @Autowired
    private AvisRepository avisRepository;

    @Autowired
    private HebergementRepository hebergementRepository;

    @GetMapping
    @Operation(summary = "Lister tous les avis", description = "Récupère la liste de tous les avis")
    public List<AvisResponse> getAll() {
        return avisRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @PostMapping
    @Operation(summary = "Créer un avis", description = "Ajoute un avis sur un hébergement (voyageur connecté)")
    public ResponseEntity<AvisResponse> create(@Valid @RequestBody AvisRequest request) {
        Long userId = CurrentUser.id();
        return hebergementRepository.findById(request.getHebergementId()).map(hebergement -> {
            Avis avis = new Avis();
            avis.setUserId(userId);
            avis.setNote(request.getNote());
            avis.setCommentaire(request.getCommentaire());
            avis.setDateCreation(LocalDateTime.now());
            avis.setHebergement(hebergement);
            Avis saved = avisRepository.save(avis);
            return ResponseEntity.ok(toResponse(saved));
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un avis", description = "Récupère les détails d'un avis par son ID")
    public ResponseEntity<AvisResponse> getById(@PathVariable Long id) {
        return avisRepository.findById(id)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un avis", description = "Met à jour la note et le commentaire d'un avis (propriétaire ou admin)")
    public ResponseEntity<AvisResponse> update(@PathVariable Long id, @Valid @RequestBody AvisRequest request) {
        return avisRepository.findById(id).map(existing -> {
            CurrentUser.exigerProprietaireOuAdmin(existing.getUserId());
            existing.setNote(request.getNote());
            existing.setCommentaire(request.getCommentaire());
            // Un avis ne change jamais d'hébergement
            Avis saved = avisRepository.save(existing);
            return ResponseEntity.ok(toResponse(saved));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un avis", description = "Supprime un avis (propriétaire ou admin)")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        return avisRepository.findById(id).map(avis -> {
            CurrentUser.exigerProprietaireOuAdmin(avis.getUserId());
            avisRepository.deleteById(id);
            return ResponseEntity.ok().<Void>build();
        }).orElse(ResponseEntity.notFound().build());
    }

    private AvisResponse toResponse(Avis avis) {
        AvisResponse response = new AvisResponse();
        response.setId(avis.getId());
        response.setUserId(avis.getUserId());
        response.setNote(avis.getNote());
        response.setCommentaire(avis.getCommentaire());
        response.setDateCreation(avis.getDateCreation());
        if (avis.getHebergement() != null) {
            response.setHebergementId(avis.getHebergement().getId());
        }
        return response;
    }
}
