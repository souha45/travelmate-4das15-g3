package com.travelmate.payment_service.service;

import com.travelmate.payment_service.client.ReservationVolClient;
import com.travelmate.payment_service.dto.RemboursementRequest;
import com.travelmate.payment_service.dto.RemboursementResponse;
import com.travelmate.payment_service.entity.Paiement;
import com.travelmate.payment_service.entity.Remboursement;
import com.travelmate.payment_service.enums.StatutPaiement;
import com.travelmate.payment_service.enums.StatutRemboursement;
import com.travelmate.payment_service.producer.PaiementProducer;
import com.travelmate.payment_service.repository.PaiementRepository;
import com.travelmate.payment_service.repository.RemboursementRepository;
import com.travelmate.payment_service.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RemboursementService {

    private static final ZoneId ZONE = ZoneId.of("Africa/Tunis");

    private final RemboursementRepository repo;
    private final PaiementRepository paiementRepo;
    private final ReservationVolClient reservationVolClient;
    private final PaiementProducer paiementProducer;

    public List<Remboursement> rechercher(Long paiementId) {
        Long uid = CurrentUser.isAdmin() ? null : CurrentUser.id();
        return repo.rechercher(paiementId, uid);
    }

    public Remboursement trouver(Long id) {
        Remboursement r = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Remboursement introuvable"));
        CurrentUser.exigerProprietaireOuAdmin(r.getPaiement().getUtilisateurId());
        return r;
    }

    @Transactional
    public Remboursement creer(RemboursementRequest data) {
        Paiement p = paiementRepo.findByReservationId(data.reservationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Aucun paiement pour cette réservation"));
        CurrentUser.exigerProprietaireOuAdmin(p.getUtilisateurId());

        if (p.getStatut() != StatutPaiement.REUSSI) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le paiement doit être REUSSI pour rembourser (statut : " + p.getStatut() + ")");
        }
        if (repo.existsByPaiementId(p.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ce paiement a déjà une demande de remboursement");
        }

        Remboursement r = new Remboursement();
        r.setPaiement(p);
        r.setMontantInitial(p.getMontant());
        r.setTauxRetenue(data.tauxRetenue() == null ? BigDecimal.ZERO : data.tauxRetenue());
        r.setMotif(data.motif());
        r.setStatut(StatutRemboursement.EN_ATTENTE);
        r.setReferenceRemboursementPasserelle(
                "RMB-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        r.setDateCreation(LocalDateTime.now(ZONE));
        calculer(r);

        Remboursement saved = repo.save(r);
        notifier("Nouveau remboursement : " + saved.getReferenceRemboursementPasserelle()
                + " (" + saved.getMontantRembourse() + ")");
        return saved;
    }

    @Transactional
    public Remboursement modifier(Long id, RemboursementRequest data) {
        Remboursement r = trouver(id);
        r.setTauxRetenue(data.tauxRetenue() == null ? BigDecimal.ZERO : data.tauxRetenue());
        r.setMotif(data.motif());
        calculer(r);
        return repo.save(r);
    }

    /** Validation admin : EFFECTUE + paiement REMBOURSE(_PARTIELLEMENT) + annulation de la réservation. */
    @Transactional
    public Remboursement valider(Long id) {
        Remboursement r = trouver(id);
        if (r.getStatut() != StatutRemboursement.EN_ATTENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le remboursement n'est pas en attente (statut : " + r.getStatut() + ")");
        }
        r.setStatut(StatutRemboursement.EFFECTUE);
        Paiement p = r.getPaiement();
        boolean partiel = r.getTauxRetenue() != null && r.getTauxRetenue().signum() > 0;
        p.setStatut(partiel ? StatutPaiement.REMBOURSE_PARTIELLEMENT : StatutPaiement.REMBOURSE);
        paiementRepo.save(p);
        repo.save(r);

        // Sync Feign : annule la réservation côté flight-service
        reservationVolClient.annuler(p.getReservationId());
        notifier("Remboursement effectué : " + r.getReferenceRemboursementPasserelle());
        return r;
    }

    @Transactional
    public Remboursement refuser(Long id) {
        Remboursement r = trouver(id);
        if (r.getStatut() != StatutRemboursement.EN_ATTENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le remboursement n'est pas en attente (statut : " + r.getStatut() + ")");
        }
        r.setStatut(StatutRemboursement.REFUSE);
        Remboursement saved = repo.save(r);
        notifier("Remboursement refusé : " + saved.getReferenceRemboursementPasserelle());
        return saved;
    }

    public void supprimer(Long id) {
        trouver(id);
        repo.deleteById(id);
    }

    private void calculer(Remboursement r) {
        if (r.getTauxRetenue() == null) {
            r.setTauxRetenue(BigDecimal.ZERO);
        }
        BigDecimal retenu = r.getMontantInitial()
                .multiply(r.getTauxRetenue())
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal rembourse = r.getMontantInitial().subtract(retenu);

        if (rembourse.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Montant remboursé nul");
        }
        r.setMontantRetenu(retenu);
        r.setMontantRembourse(rembourse);
    }

    public RemboursementResponse versResponse(Remboursement r) {
        Paiement p = r.getPaiement();
        return new RemboursementResponse(
                r.getId(), p.getTypeReservation(), p.getMontant(), p.getDevise(),
                p.getMethodePaiement(), r.getStatut(), r.getMontantInitial(),
                r.getTauxRetenue(), r.getMontantRetenu(), r.getMontantRembourse(),
                r.getMotif(), r.getReferenceRemboursementPasserelle(),
                r.getDateCreation(), p.getReference());
    }

    /** RabbitMQ ne doit jamais faire échouer le traitement principal. */
    private void notifier(String message) {
        try {
            paiementProducer.envoyerNotification(message);
        } catch (Exception e) {
            System.err.println("Échec envoi notification RabbitMQ : " + e.getMessage());
        }
    }
}