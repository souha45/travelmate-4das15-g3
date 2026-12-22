package com.travelmate.hebergement.controllers;

import com.travelmate.hebergement.dtos.ReservationRequest;
import com.travelmate.hebergement.dtos.ReservationResponse;
import com.travelmate.hebergement.enums.StatutReservation;
import com.travelmate.hebergement.service.ReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accommodations/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    // 1. Voir toutes les réservations
    @GetMapping
    public List<ReservationResponse> getAllReservations() {
        return reservationService.getAllReservations();
    }

    // 1.5. Voir mes réservations (voyageur connecté)
    @GetMapping("/moi")
    public List<ReservationResponse> getMesReservations() {
        return reservationService.getMesReservations();
    }

    // 2. Lire une réservation par ID
    @GetMapping("/{id}")
    public ResponseEntity<ReservationResponse> getById(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(reservationService.getById(id));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // 3. Créer une réservation pour une chambre
    @PostMapping("/chambres/{chambreId}")
    public ResponseEntity<ReservationResponse> createReservation(@PathVariable Long chambreId, @Valid @RequestBody ReservationRequest request) {
        try {
            return ResponseEntity.ok(reservationService.createReservation(chambreId, request));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // 4. Mettre à jour une réservation (complète)
    @PutMapping("/{id}")
    public ResponseEntity<ReservationResponse> update(@PathVariable Long id, @Valid @RequestBody ReservationRequest request) {
        try {
            return ResponseEntity.ok(reservationService.update(id, request));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // 5. Changer le statut d'une réservation (ex: Confirmer ou Annuler)
    @PutMapping("/{id}/statut")
    public ResponseEntity<ReservationResponse> updateStatut(@PathVariable Long id, @RequestParam StatutReservation nouveauStatut) {
        try {
            return ResponseEntity.ok(reservationService.updateStatut(id, nouveauStatut));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // 6. Supprimer une réservation
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        try {
            reservationService.delete(id);
            return ResponseEntity.ok().<Void>build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
}