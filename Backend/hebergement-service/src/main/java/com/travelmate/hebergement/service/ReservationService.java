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
import com.travelmate.hebergement.exception.BusinessException;
import com.travelmate.hebergement.exception.ConflictException;
import com.travelmate.hebergement.exception.ForbiddenException;
import com.travelmate.hebergement.exception.ResourceNotFoundException;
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
    private final VerificationUtilisateurService verificationUtilisateurService;

    public List<ReservationResponse> getAllReservations() {
        if (!CurrentUser.isAdmin()) {
            throw new ForbiddenException("Accès réservé aux administrateurs");
        }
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
                .orElseThrow(() -> new ResourceNotFoundException("Réservation introuvable avec l'id " + id));
        CurrentUser.exigerProprietaireOuAdmin(reservation.getUserId());
        return mapper.toResponse(reservation);
    }

    @Transactional
    public ReservationResponse createReservation(Long chambreId, ReservationRequest request) {
        Long userId = CurrentUser.id();
        verificationUtilisateurService.verifierVoyageurActif(userId);

        Chambre chambre = chambreRepository.findById(chambreId)
                .orElseThrow(() -> new ResourceNotFoundException("Chambre introuvable avec l'id " + chambreId));

        // Vérification des dates
        LocalDate dateArrivee = request.getDateArrivee();
        LocalDate dateDepart = request.getDateDepart();
        if (dateArrivee == null || dateDepart == null) {
            throw new BusinessException("Les dates d'arrivée et de départ sont obligatoires");
        }
        if (dateArrivee.isAfter(dateDepart) || dateArrivee.isEqual(dateDepart)) {
            throw new BusinessException("La date d'arrivée doit être avant la date de départ");
        }
        if (dateArrivee.isBefore(LocalDate.now())) {
            throw new BusinessException("La date d'arrivée ne peut pas être dans le passé");
        }

        // Vérification du nombre de personnes
        if (request.getNbPersonnes() == null || request.getNbPersonnes() <= 0) {
            throw new BusinessException("Le nombre de personnes doit être au moins 1");
        }
        if (request.getNbPersonnes() > chambre.getCapacite()) {
            throw new BusinessException("Le nombre de personnes ne peut pas dépasser la capacité de la chambre (" + chambre.getCapacite() + ")");
        }

        // Réservation des nuits avec verrou pessimiste
        reserverNuits(chambre, dateArrivee, dateDepart);

        // Calcul automatique du prix total
        long nombreNuits = ChronoUnit.DAYS.between(dateArrivee, dateDepart);
        BigDecimal prixParNuit = chambre.getPrixParNuit();
        if (prixParNuit == null || prixParNuit.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Le prix par nuit de la chambre est invalide");
        }
        BigDecimal prixTotal = prixParNuit.multiply(BigDecimal.valueOf(nombreNuits));

        ReservationHebergement reservation = mapper.toEntity(request);
        reservation.setUserId(userId);
        reservation.setChambre(chambre);
        reservation.setDateCreation(LocalDateTime.now());
        reservation.setPrixTotal(prixTotal);
        reservation.setStatut(StatutReservation.EN_ATTENTE);
        reservation.setPaymentId(null);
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
                .orElseThrow(() -> new ResourceNotFoundException("Réservation introuvable avec l'id " + id));
        CurrentUser.exigerProprietaireOuAdmin(existing.getUserId());

        // Seules les réservations EN_ATTENTE peuvent être modifiées
        if (existing.getStatut() != StatutReservation.EN_ATTENTE) {
            throw new BusinessException("Seules les réservations en attente peuvent être modifiées");
        }

        // Libérer le stock des anciennes dates
        libererNuits(existing.getChambre(), existing.getDateArrivee(), existing.getDateDepart());

        // Réserver avec les nouvelles dates
        LocalDate nouvelleDateArrivee = request.getDateArrivee();
        LocalDate nouvelleDateDepart = request.getDateDepart();
        if (nouvelleDateArrivee == null || nouvelleDateDepart == null) {
            throw new BusinessException("Les dates d'arrivée et de départ sont obligatoires");
        }
        if (nouvelleDateArrivee.isAfter(nouvelleDateDepart) || nouvelleDateArrivee.isEqual(nouvelleDateDepart)) {
            throw new BusinessException("La date d'arrivée doit être avant la date de départ");
        }
        if (nouvelleDateArrivee.isBefore(LocalDate.now())) {
            throw new BusinessException("La date d'arrivée ne peut pas être dans le passé");
        }

        // Vérification du nombre de personnes
        if (request.getNbPersonnes() == null || request.getNbPersonnes() <= 0) {
            throw new BusinessException("Le nombre de personnes doit être au moins 1");
        }
        if (request.getNbPersonnes() > existing.getChambre().getCapacite()) {
            throw new BusinessException("Le nombre de personnes ne peut pas dépasser la capacité de la chambre (" + existing.getChambre().getCapacite() + ")");
        }

        reserverNuits(existing.getChambre(), nouvelleDateArrivee, nouvelleDateDepart);

        // Recalculer le prix
        long nombreNuits = ChronoUnit.DAYS.between(nouvelleDateArrivee, nouvelleDateDepart);
        BigDecimal prixTotal = existing.getChambre().getPrixParNuit().multiply(BigDecimal.valueOf(nombreNuits));

        existing.setDateArrivee(nouvelleDateArrivee);
        existing.setDateDepart(nouvelleDateDepart);
        existing.setNbPersonnes(request.getNbPersonnes());
        existing.setPrixTotal(prixTotal);
        // Ne jamais modifier userId, paymentId, statut

        ReservationHebergement saved = reservationRepository.save(existing);
        return mapper.toResponse(saved);
    }

    @Transactional
    public ReservationResponse updateStatut(Long id, StatutReservation nouveauStatut) {
        ReservationHebergement reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Réservation introuvable avec l'id " + id));

        StatutReservation ancienStatut = reservation.getStatut();
        Long partenaireId = reservation.getChambre().getHebergement().getPartenaireId();

        // Vérifier que la transition est autorisée
        if (!transitionAutorisee(ancienStatut, nouveauStatut)) {
            throw new BusinessException("Transition de statut non autorisée : " + ancienStatut + " -> " + nouveauStatut);
        }

        // Vérifier les autorisations selon le nouveau statut
        if (nouveauStatut == StatutReservation.CONFIRMEE) {
            // CONFIRMEE : Partenaire (propriétaire de l'hébergement) OU Admin
            if (!CurrentUser.isAdmin() && !CurrentUser.estProprietaireHebergement(partenaireId)) {
                throw new ForbiddenException("Seul le partenaire de l'hébergement ou un administrateur peut confirmer une réservation");
            }
        } else if (nouveauStatut == StatutReservation.TERMINEE) {
            // TERMINEE : Partenaire OU Admin
            if (!CurrentUser.isAdmin() && !CurrentUser.estProprietaireHebergement(partenaireId)) {
                throw new ForbiddenException("Seul le partenaire de l'hébergement ou un administrateur peut terminer une réservation");
            }
        } else if (nouveauStatut == StatutReservation.ANNULEE) {
            // ANNULEE : Voyageur (propriétaire de la réservation) OU Partenaire OU Admin
            if (!CurrentUser.isAdmin() && !CurrentUser.estProprietaireHebergement(partenaireId) && !CurrentUser.id().equals(reservation.getUserId())) {
                throw new ForbiddenException("Seul le voyageur, le partenaire de l'hébergement ou un administrateur peut annuler une réservation");
            }
        }

        reservation.setStatut(nouveauStatut);
        ReservationHebergement saved = reservationRepository.save(reservation);

        // En cas d'annulation, rendre le stock
        if (nouveauStatut == StatutReservation.ANNULEE) {
            libererNuits(reservation.getChambre(), reservation.getDateArrivee(), reservation.getDateDepart());
        }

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
                .orElseThrow(() -> new ResourceNotFoundException("Réservation introuvable avec l'id " + id));
        CurrentUser.exigerProprietaireOuAdmin(reservation.getUserId());

        // Si EN_ATTENTE ou CONFIRMEE, rendre le stock avant suppression
        if (reservation.getStatut() == StatutReservation.EN_ATTENTE || reservation.getStatut() == StatutReservation.CONFIRMEE) {
            libererNuits(reservation.getChambre(), reservation.getDateArrivee(), reservation.getDateDepart());
        }

        reservationRepository.deleteById(id);
    }

    private void reserverNuits(Chambre chambre, LocalDate dateArrivee, LocalDate dateDepart) {
        for (LocalDate date = dateArrivee; date.isBefore(dateDepart); date = date.plusDays(1)) {
            LocalDate dateFinale = date;
            Disponibilite disponibilite = disponibiliteRepository.findByChambreIdAndDateForUpdate(chambre.getId(), dateFinale)
                    .orElseThrow(() -> new ConflictException("La chambre n'est pas disponible pour la date " + dateFinale));
            if (disponibilite.getQuantiteRestante() <= 0) {
                throw new ConflictException("La chambre n'est pas disponible pour la date " + dateFinale + " (stock épuisé)");
            }
            disponibilite.setQuantiteRestante(disponibilite.getQuantiteRestante() - 1);
            disponibiliteRepository.save(disponibilite);
        }
    }

    private void libererNuits(Chambre chambre, LocalDate dateArrivee, LocalDate dateDepart) {
        for (LocalDate date = dateArrivee; date.isBefore(dateDepart); date = date.plusDays(1)) {
            LocalDate dateFinale = date;
            Disponibilite disponibilite = disponibiliteRepository.findByChambreIdAndDateForUpdate(chambre.getId(), dateFinale)
                    .orElse(null);
            if (disponibilite != null) {
                int nouvelleQuantite = disponibilite.getQuantiteRestante() + 1;
                if (nouvelleQuantite > chambre.getNombreTotal()) {
                    nouvelleQuantite = chambre.getNombreTotal();
                }
                disponibilite.setQuantiteRestante(nouvelleQuantite);
                disponibiliteRepository.save(disponibilite);
            }
        }
    }

    private boolean transitionAutorisee(StatutReservation ancien, StatutReservation nouveau) {
        return switch (ancien) {
            case EN_ATTENTE -> nouveau == StatutReservation.CONFIRMEE || nouveau == StatutReservation.ANNULEE;
            case CONFIRMEE -> nouveau == StatutReservation.ANNULEE || nouveau == StatutReservation.TERMINEE;
            default -> false;
        };
    }
}
