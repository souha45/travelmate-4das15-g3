package com.travelmate.hebergement.controllers;

import com.travelmate.hebergement.dtos.PhotoRequest;
import com.travelmate.hebergement.dtos.PhotoResponse;
import com.travelmate.hebergement.entities.Photo;
import com.travelmate.hebergement.repositories.HebergementRepository;
import com.travelmate.hebergement.repositories.PhotoRepository;
import com.travelmate.hebergement.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/accommodations/photos")
@Tag(name = "Photos", description = "Gestion des photos d'hébergement (partenaires gèrent leurs hébergements, admin gère tout)")
public class PhotoController {

    @Autowired
    private PhotoRepository photoRepository;

    @Autowired
    private HebergementRepository hebergementRepository;

    @GetMapping
    @Operation(summary = "Lister toutes les photos", description = "Récupère la liste de toutes les photos")
    public List<PhotoResponse> getAll() {
        return photoRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @PostMapping
    @Operation(summary = "Ajouter une photo", description = "Ajoute une photo à un hébergement (propriétaire ou admin)")
    public ResponseEntity<PhotoResponse> create(@Valid @RequestBody PhotoRequest request) {
        return hebergementRepository.findById(request.getHebergementId()).map(hebergement -> {
            CurrentUser.exigerProprietaireOuAdmin(hebergement.getPartenaireId());
            Photo photo = new Photo();
            photo.setUrl(request.getUrl());
            photo.setOrdre(request.getOrdre());
            photo.setHebergement(hebergement);
            Photo saved = photoRepository.save(photo);
            return ResponseEntity.ok(toResponse(saved));
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une photo", description = "Récupère les détails d'une photo par son ID")
    public ResponseEntity<PhotoResponse> getById(@PathVariable Long id) {
        return photoRepository.findById(id)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une photo", description = "Met à jour l'URL et l'ordre d'une photo (propriétaire ou admin)")
    public ResponseEntity<PhotoResponse> update(@PathVariable Long id, @Valid @RequestBody PhotoRequest request) {
        return photoRepository.findById(id).map(existing -> {
            CurrentUser.exigerProprietaireOuAdmin(existing.getHebergement().getPartenaireId());
            existing.setUrl(request.getUrl());
            existing.setOrdre(request.getOrdre());
            // Une photo ne change jamais d'hébergement
            Photo saved = photoRepository.save(existing);
            return ResponseEntity.ok(toResponse(saved));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une photo", description = "Supprime une photo (propriétaire ou admin)")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        return photoRepository.findById(id).map(photo -> {
            CurrentUser.exigerProprietaireOuAdmin(photo.getHebergement().getPartenaireId());
            photoRepository.deleteById(id);
            return ResponseEntity.ok().<Void>build();
        }).orElse(ResponseEntity.notFound().build());
    }

    private PhotoResponse toResponse(Photo photo) {
        PhotoResponse response = new PhotoResponse();
        response.setId(photo.getId());
        response.setUrl(photo.getUrl());
        response.setOrdre(photo.getOrdre());
        if (photo.getHebergement() != null) {
            response.setHebergementId(photo.getHebergement().getId());
        }
        return response;
    }
}
