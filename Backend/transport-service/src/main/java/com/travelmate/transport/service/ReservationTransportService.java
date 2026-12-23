package com.travelmate.transport.service;

import com.travelmate.transport.entity.ReservationTransport;
import com.travelmate.transport.entity.enums.StatutReservation;
import com.travelmate.transport.producer.TransportProducer;
import com.travelmate.transport.repository.ReservationTransportRepository;
import com.travelmate.transport.repository.VehiculeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ReservationTransportService {

    private final ReservationTransportRepository reservationRepository;
    private final VehiculeRepository vehiculeRepository;
    private final TransportProducer transportProducer;

    public List<ReservationTransport> findAll() {
        return reservationRepository.findAll();
    }

    public Optional<ReservationTransport> findById(String id) {
        return reservationRepository.findById(id);
    }

    private double calculerPrixTotal(String vehiculeId, LocalDate dateDebut, LocalDate dateFin) {
        if (vehiculeId == null || dateDebut == null || dateFin == null) {
            return 0.0;
        }
        long jours = Math.max(1, ChronoUnit.DAYS.between(dateDebut, dateFin));
        return vehiculeRepository.findById(vehiculeId)
                .map(v -> jours * v.getPrixParJour())
                .orElse(0.0);
    }

    public ReservationTransport save(ReservationTransport reservation) {
        reservation.setStatut(StatutReservation.EN_ATTENTE);
        reservation.setPrixTotal(calculerPrixTotal(
                reservation.getVehiculeId(), reservation.getDateDebut(), reservation.getDateFin()));
        ReservationTransport saved = reservationRepository.save(reservation);
        transportProducer.envoyerNotification("Nouvelle réservation transport disponible : " + saved.getId());
        return saved;
    }

    public Optional<ReservationTransport> update(String id, ReservationTransport details) {
        return reservationRepository.findById(id).map(r -> {
            r.setDateDebut(details.getDateDebut());
            r.setDateFin(details.getDateFin());
            r.setPrixTotal(calculerPrixTotal(r.getVehiculeId(), details.getDateDebut(), details.getDateFin()));
            return reservationRepository.save(r);
        });
    }

    public boolean deleteById(String id) {
        if (reservationRepository.existsById(id)) {
            reservationRepository.deleteById(id);
            return true;
        }
        return false;
    }
}
