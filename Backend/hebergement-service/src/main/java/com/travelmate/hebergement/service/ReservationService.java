package com.travelmate.hebergement.service;

import com.travelmate.hebergement.dtos.ReservationMapper;
import com.travelmate.hebergement.dtos.ReservationRequest;
import com.travelmate.hebergement.dtos.ReservationResponse;
import com.travelmate.hebergement.entities.Chambre;
import com.travelmate.hebergement.entities.Disponibilite;
import com.travelmate.hebergement.entities.ReservationHebergement;
import com.travelmate.hebergement.enums.StatutReservation;
import com.travelmate.hebergement.event.EvenementPublisher;
import com.travelmate.hebergement.event.TypeEvenement;
import com.travelmate.hebergement.repositories.ChambreRepository;
import com.travelmate.hebergement.repositories.DisponibiliteRepository;
import com.travelmate.hebergement.repositories.ReservationRepository;
import com.travelmate.hebergement.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final ChambreRepository chambreRepository;
    private final DisponibiliteRepository disponibiliteRepository;
    private final ReservationMapper mapper;
    private final EvenementPublisher evenementPublisher;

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
        Chambre chambre = chambreRepository.findById(chambreId)
                .orElseThrow(() -> new RuntimeException("Chambre introuvable avec l'id " + chambreId));

        // Vérification des dates
        LocalDate dateArrivee = request.getDateArrivee();
        LocalDate dateDepart = request.getDateDepart();
        if (dateArrivee == null || dateDepart == null) {
            throw new RuntimeException("Les dates d'arrivée et de départ sont obligatoires");
        }
        if (dateArrivee.isAfter(dateDepart) || dateArrivee.isEqual(dateDepart)) {
            throw new RuntimeException("La date d'arrivée doit être avant la date de départ");
        }
        if (dateArrivee.isBefore(LocalDate.now())) {
            throw new RuntimeException("La date d'arrivée ne peut pas être dans le passé");
        }

        // Vérification de disponibilité basique
        long nombreNuits = ChronoUnit.DAYS.between(dateArrivee, dateDepart);
        for (LocalDate date = dateArrivee; date.isBefore(dateDepart); date = date.plusDays(1)) {
            Disponibilite disponibilite = disponibiliteRepository.findByChambreIdAndDate(chambreId, date).orElse(null);
            if (disponibilite == null || disponibilite.getQuantiteRestante() <= 0) {
                throw new RuntimeException("La chambre n'est pas disponible pour la date " + date);
            }
        }

        // Calcul automatique du prix total
        BigDecimal prixParNuit = chambre.getPrixParNuit();
        if (prixParNuit == null || prixParNuit.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Le prix par nuit de la chambre est invalide");
        }
        BigDecimal prixTotal = prixParNuit.multiply(BigDecimal.valueOf(nombreNuits));

        ReservationHebergement reservation = mapper.toEntity(request);
        reservation.setUserId(userId);
        reservation.setChambre(chambre);
        reservation.setDateCreation(LocalDateTime.now());
        reservation.setPrixTotal(prixTotal);
        if (reservation.getStatut() == null) {
            reservation.setStatut(StatutReservation.EN_ATTENTE);
        }
        ReservationHebergement saved = reservationRepository.save(reservation);

        // Publier l'événement de réservation créée
        evenementPublisher.publier(TypeEvenement.RESERVATION_CREEE, userId, "RES-" + saved.getId(),
                Map.of("hebergementNom", chambre.getHebergement().getNom(),
                        "chambreType", chambre.getType().name(),
                        "dateArrivee", dateArrivee.toString(),
                        "dateDepart", dateDepart.toString(),
                        "prixTotal", prixTotal.toString()));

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

        // Publier l'événement approprié selon le nouveau statut
        if (nouveauStatut == StatutReservation.CONFIRMEE) {
            evenementPublisher.publier(TypeEvenement.RESERVATION_CONFIRMEE, reservation.getUserId(),
                    "RES-" + id, Map.of("hebergementNom", reservation.getChambre().getHebergement().getNom()));
        } else if (nouveauStatut == StatutReservation.ANNULEE) {
            evenementPublisher.publier(TypeEvenement.RESERVATION_ANNULEE, reservation.getUserId(),
                    "RES-" + id, Map.of("hebergementNom", reservation.getChambre().getHebergement().getNom()));
        }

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
