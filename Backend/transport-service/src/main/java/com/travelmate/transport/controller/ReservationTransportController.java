package com.travelmate.transport.controller;

import com.travelmate.transport.entity.ReservationTransport;
import com.travelmate.transport.producer.TransportProducer;
import com.travelmate.transport.security.CurrentUser;
import com.travelmate.transport.service.ReservationTransportService;
import com.travelmate.transport.service.VehiculeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/transports/reservations")
@RequiredArgsConstructor
public class ReservationTransportController {

    private final ReservationTransportService reservationService;
    private final VehiculeService vehiculeService;
    private final TransportProducer transportProducer;

    /** Vrai si la réservation concerne un véhicule appartenant au partenaire connecté. */
    private boolean estVehiculeDuPartenaire(ReservationTransport r) {
        if (!CurrentUser.isPartenaire() || r.getVehiculeId() == null) {
            return false;
        }
        Long moi = CurrentUser.id();
        return vehiculeService.findById(r.getVehiculeId())
                .map(v -> moi.equals(v.getPartenaireId()))
                .orElse(false);
    }

    @GetMapping
    public List<ReservationTransport> getAllReservations() {
        List<ReservationTransport> toutes = reservationService.findAll();
        if (CurrentUser.isAdmin()) {
            return toutes;
        }
        Long moi = CurrentUser.id();
        return toutes.stream()
                .filter(r -> moi.equals(r.getUserId()) || estVehiculeDuPartenaire(r))
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReservationTransport> getReservationById(@PathVariable String id) {
        Optional<ReservationTransport> existing = reservationService.findById(id);
        if (existing.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        ReservationTransport r = existing.get();
        if (!estVehiculeDuPartenaire(r)) {
            CurrentUser.requireOwnerOrAdmin(r.getUserId());
        }
        return ResponseEntity.ok(r);
    }

    @PostMapping("/{vehiculeId}")
    @PreAuthorize("hasRole('VOYAGEUR')")
    public ReservationTransport createReservation(@PathVariable String vehiculeId,
                                                  @RequestBody ReservationTransport reservation) {
        reservation.setId(null);
        reservation.setVehiculeId(vehiculeId);
        reservation.setUserId(CurrentUser.id());   // vient du token
        ReservationTransport saved = reservationService.save(reservation);
        transportProducer.notifierReservationCreee(saved);
        return saved;
    }

    public record ReservationDateRequest(LocalDate dateDebut, LocalDate dateFin) {}

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('VOYAGEUR','ADMINISTRATEUR')")
    public ResponseEntity<ReservationTransport> updateReservation(@PathVariable String id,
                                                                  @RequestBody ReservationDateRequest request) {
        Optional<ReservationTransport> existing = reservationService.findById(id);
        if (existing.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        CurrentUser.requireOwnerOrAdmin(existing.get().getUserId());
        ReservationTransport details = new ReservationTransport();
        details.setDateDebut(request.dateDebut());
        details.setDateFin(request.dateFin());
        details.setUserId(existing.get().getUserId());
        return reservationService.update(id, details)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('VOYAGEUR','ADMINISTRATEUR')")
    public ResponseEntity<Void> deleteReservation(@PathVariable String id) {
        Optional<ReservationTransport> existing = reservationService.findById(id);
        if (existing.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        CurrentUser.requireOwnerOrAdmin(existing.get().getUserId());
        return reservationService.deleteById(id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}