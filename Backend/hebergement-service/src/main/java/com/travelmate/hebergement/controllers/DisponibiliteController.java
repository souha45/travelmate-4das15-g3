package com.travelmate.hebergement.controllers;

import com.travelmate.hebergement.dtos.DisponibiliteMapper;
import com.travelmate.hebergement.dtos.DisponibiliteRequest;
import com.travelmate.hebergement.dtos.DisponibiliteResponse;
import com.travelmate.hebergement.entities.Chambre;
import com.travelmate.hebergement.entities.Disponibilite;
import com.travelmate.hebergement.exception.BusinessException;
import com.travelmate.hebergement.exception.ConflictException;
import com.travelmate.hebergement.repositories.ChambreRepository;
import com.travelmate.hebergement.repositories.DisponibiliteRepository;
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
@RequestMapping("/api/accommodations")
@Tag(name = "Disponibilités", description = "Gestion des disponibilités et stocks des chambres (partenaires gèrent leurs hébergements, admin gère tout)")
public class DisponibiliteController {

    @Autowired
    private DisponibiliteRepository disponibiliteRepository;

    @Autowired
    private ChambreRepository chambreRepository;

    @Autowired
    private DisponibiliteMapper mapper;

    @GetMapping("/chambres/{chambreId}/disponibilites")
    @Operation(summary = "Lister les disponibilités d'une chambre", description = "Récupère toutes les disponibilités pour une chambre spécifique")
    public ResponseEntity<List<DisponibiliteResponse>> getDisponibilitesByChambre(@PathVariable Long chambreId) {
        if (!chambreRepository.existsById(chambreId)) {
            return ResponseEntity.notFound().build();
        }
        List<Disponibilite> dispos = disponibiliteRepository.findByChambreId(chambreId);
        List<DisponibiliteResponse> responses = dispos.stream()
                .map(mapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @PostMapping("/chambres/{chambreId}/disponibilites")
    @Operation(summary = "Ajouter une disponibilité", description = "Ajoute une disponibilité pour une chambre (propriétaire ou admin, vérifie les doublons et la quantité)")
    public ResponseEntity<DisponibiliteResponse> createDisponibilite(@PathVariable Long chambreId, @Valid @RequestBody DisponibiliteRequest request) {
        return chambreRepository.findById(chambreId).map(chambre -> {
            CurrentUser.exigerProprietaireOuAdmin(chambre.getHebergement().getPartenaireId());

            // Vérifier si une disponibilité existe déjà pour cette chambre et cette date
            disponibiliteRepository.findByChambreIdAndDate(chambreId, request.getDate()).ifPresent(existing -> {
                throw new ConflictException("Une disponibilité existe déjà pour cette chambre à cette date");
            });

            // Vérifier que la quantité ne dépasse pas le nombre total de chambres
            if (request.getQuantiteRestante() != null && request.getQuantiteRestante() > chambre.getNombreTotal()) {
                throw new BusinessException("La quantité restante ne peut pas dépasser le nombre total de chambres (" + chambre.getNombreTotal() + ")");
            }

            Disponibilite disponibilite = mapper.toEntity(request);
            disponibilite.setChambre(chambre);
            Disponibilite saved = disponibiliteRepository.save(disponibilite);
            return ResponseEntity.ok(mapper.toResponse(saved));
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/disponibilites/{id}")
    @Operation(summary = "Consulter une disponibilité", description = "Récupère les détails d'une disponibilité par son ID")
    public ResponseEntity<DisponibiliteResponse> getById(@PathVariable Long id) {
        return disponibiliteRepository.findById(id)
                .map(mapper::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/disponibilites/{id}")
    @Operation(summary = "Modifier une disponibilité", description = "Met à jour la date, la quantité et le prix d'une disponibilité (propriétaire ou admin)")
    public ResponseEntity<DisponibiliteResponse> update(@PathVariable Long id, @Valid @RequestBody DisponibiliteRequest request) {
        return disponibiliteRepository.findById(id).map(existing -> {
            CurrentUser.exigerProprietaireOuAdmin(existing.getChambre().getHebergement().getPartenaireId());

            // Si la date change, vérifier qu'il n'y a pas de doublon
            if (!existing.getDate().equals(request.getDate())) {
                disponibiliteRepository.findByChambreIdAndDate(existing.getChambre().getId(), request.getDate()).ifPresent(duplicate -> {
                    throw new ConflictException("Une disponibilité existe déjà pour cette chambre à cette date");
                });
            }

            // Vérifier que la quantité ne dépasse pas le nombre total de chambres
            if (request.getQuantiteRestante() != null && request.getQuantiteRestante() > existing.getChambre().getNombreTotal()) {
                throw new BusinessException("La quantité restante ne peut pas dépasser le nombre total de chambres (" + existing.getChambre().getNombreTotal() + ")");
            }

            existing.setDate(request.getDate());
            existing.setQuantiteRestante(request.getQuantiteRestante());
            existing.setPrix(request.getPrix());
            Disponibilite saved = disponibiliteRepository.save(existing);
            return ResponseEntity.ok(mapper.toResponse(saved));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/disponibilites/{id}")
    @Operation(summary = "Supprimer une disponibilité", description = "Supprime une disponibilité (propriétaire ou admin)")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        return disponibiliteRepository.findById(id).map(disponibilite -> {
            CurrentUser.exigerProprietaireOuAdmin(disponibilite.getChambre().getHebergement().getPartenaireId());
            disponibiliteRepository.deleteById(id);
            return ResponseEntity.ok().<Void>build();
        }).orElse(ResponseEntity.notFound().build());
    }
}