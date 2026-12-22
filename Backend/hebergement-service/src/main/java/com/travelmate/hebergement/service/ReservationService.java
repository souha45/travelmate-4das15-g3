package com.travelmate.hebergement.service;

import com.travelmate.hebergement.dtos.ReservationMapper;
import com.travelmate.hebergement.dtos.ReservationRequest;
import com.travelmate.hebergement.dtos.ReservationResponse;
import com.travelmate.hebergement.entities.ReservationHebergement;
import com.travelmate.hebergement.enums.StatutReservation;
import com.travelmate.hebergement.repositories.ChambreRepository;
import com.travelmate.hebergement.repositories.ReservationRepository;
import com.travelmate.hebergement.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final ChambreRepository chambreRepository;
    private final ReservationMapper mapper;

    public List<ReservationResponse> getAllReservations() {
        return reservationRepository.findAll().stream()
                .map(mapper::toResponse)
                .collect(Collectors.toList());
    }

    public List<ReservationResponse> getMesReservations() {
        Long userId = CurrentUser.id();
        return reservationRepository.findByUserId(userId).stream()
                .map(mapper::toResponse)
                .collect(Collectors.toList());
    }

    public ReservationResponse getById(Long id) {
        ReservationHebergement reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Réservation introuvable avec l'id " + id));
        return mapper.toResponse(reservation);
    }

    @Transactional
    public ReservationResponse createReservation(Long chambreId, ReservationRequest request) {
        Long userId = CurrentUser.id();
        var chambre = chambreRepository.findById(chambreId)
                .orElseThrow(() -> new RuntimeException("Chambre introuvable avec l'id " + chambreId));
        ReservationHebergement reservation = mapper.toEntity(request);
        reservation.setUserId(userId);
        reservation.setChambre(chambre);
        reservation.setDateCreation(LocalDateTime.now());
        if (reservation.getStatut() == null) {
            reservation.setStatut(StatutReservation.EN_ATTENTE);
        }
        ReservationHebergement saved = reservationRepository.save(reservation);
        return mapper.toResponse(saved);
    }

    @Transactional
    public ReservationResponse update(Long id, ReservationRequest request) {
        ReservationHebergement existing = reservationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Réservation introuvable avec l'id " + id));
        CurrentUser.exigerProprietaireOuAdmin(existing.getUserId());
        existing.setPaymentId(request.getPaymentId());
        existing.setDateArrivee(request.getDateArrivee());
        existing.setDateDepart(request.getDateDepart());
        existing.setNbPersonnes(request.getNbPersonnes());
        existing.setPrixTotal(request.getPrixTotal());
        if (request.getStatut() != null) {
            existing.setStatut(request.getStatut());
        }
        ReservationHebergement saved = reservationRepository.save(existing);
        return mapper.toResponse(saved);
    }

    @Transactional
    public ReservationResponse updateStatut(Long id, StatutReservation nouveauStatut) {
        ReservationHebergement reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Réservation introuvable avec l'id " + id));
        CurrentUser.exigerProprietaireOuAdmin(reservation.getUserId());
        reservation.setStatut(nouveauStatut);
        ReservationHebergement saved = reservationRepository.save(reservation);
        return mapper.toResponse(saved);
    }

    @Transactional
    public void delete(Long id) {
        ReservationHebergement reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Réservation introuvable avec l'id " + id));
        CurrentUser.exigerProprietaireOuAdmin(reservation.getUserId());
        reservationRepository.deleteById(id);
    }
}
