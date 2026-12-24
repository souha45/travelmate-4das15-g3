package com.travelmate.hebergement.controllers;

import com.travelmate.hebergement.dtos.ReservationRequest;
import com.travelmate.hebergement.dtos.ReservationResponse;
import com.travelmate.hebergement.enums.StatutReservation;
import com.travelmate.hebergement.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accommodations/reservations")
@RequiredArgsConstructor
@Tag(name = "Réservations", description = "Gestion des réservations d'hébergement (voyageurs créent, partenaires confirment, admin gère tout)")
public class ReservationController {

    private final ReservationService reservationService;

    @GetMapping
    @Operation(summary = "Lister toutes les réservations", description = "Récupère toutes les réservations (administrateur uniquement)")
    public List<ReservationResponse> getAllReservations() {
        return reservationService.getAllReservations();
    }

    @GetMapping("/moi")
    @Operation(summary = "Lister mes réservations", description = "Récupère les réservations du voyageur connecté")
    public List<ReservationResponse> getMesReservations() {
        return reservationService.getMesReservations();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une réservation", description = "Récupère les détails d'une réservation par son ID (propriétaire ou admin)")
    public ResponseEntity<ReservationResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(reservationService.getById(id));
    }

    @PostMapping("/chambres/{chambreId}")
    @Operation(summary = "Créer une réservation", description = "Réserve une chambre pour le voyageur connecté (dates et nombre de personnes requis)")
    public ResponseEntity<ReservationResponse> createReservation(@PathVariable Long chambreId, @Valid @RequestBody ReservationRequest request) {
        return ResponseEntity.ok(reservationService.createReservation(chambreId, request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une réservation", description = "Met à jour les dates et le nombre de personnes d'une réservation EN_ATTENTE (propriétaire ou admin)")
    public ResponseEntity<ReservationResponse> update(@PathVariable Long id, @Valid @RequestBody ReservationRequest request) {
        return ResponseEntity.ok(reservationService.update(id, request));
    }

    @PutMapping("/{id}/statut")
    @Operation(summary = "Changer le statut d'une réservation", description = "Change le statut (CONFIRMEE partenaire ou admin, ANNULEE voyageur/partenaire/admin, TERMINEE partenaire ou admin)")
    public ResponseEntity<ReservationResponse> updateStatut(@PathVariable Long id, @RequestParam StatutReservation nouveauStatut) {
        return ResponseEntity.ok(reservationService.updateStatut(id, nouveauStatut));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une réservation", description = "Supprime une réservation (propriétaire ou admin) avec restitution du stock si EN_ATTENTE ou CONFIRMEE")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        reservationService.delete(id);
        return ResponseEntity.ok().<Void>build();
    }
}