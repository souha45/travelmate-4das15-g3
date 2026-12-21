package com.travelmate.payment_service.service;

import com.travelmate.payment_service.dto.RemboursementRequest;
import com.travelmate.payment_service.dto.RemboursementResponse;
import com.travelmate.payment_service.entity.Paiement;
import com.travelmate.payment_service.entity.Remboursement;
import com.travelmate.payment_service.enums.StatutPaiement;
import com.travelmate.payment_service.enums.StatutRemboursement;
import com.travelmate.payment_service.repository.PaiementRepository;
import com.travelmate.payment_service.repository.RemboursementRepository;
import com.travelmate.payment_service.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RemboursementService {

    private final RemboursementRepository repo;
    private final PaiementRepository paiementRepo;
    private final JdbcTemplate jdbc;

    private static final ZoneId ZONE = ZoneId.of("Africa/Tunis");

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
        // 1. Crée le paiement
        Paiement p = new Paiement();
        p.setUtilisateurId(CurrentUser.id());
        p.setReference("PAY-" + LocalDate.now(ZONE).format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        p.setReservationReference("RES-" + LocalDate.now(ZONE).format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        p.setReservationId(jdbc.queryForObject("SELECT nextval('reservation_id_seq')", Long.class));
        p.setTypeReservation(data.typeReservation());
        p.setMontant(data.montant());
        p.setDevise(data.devise() == null ? "EUR" : data.devise());
        p.setMethodePaiement(data.methodePaiement());
        p.setStatut(data.statut() == null ? StatutPaiement.EN_ATTENTE : data.statut());
        paiementRepo.save(p);

        // 2. Crée le remboursement lié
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
        return repo.save(r);
    }

    @Transactional
    public Remboursement modifier(Long id, RemboursementRequest data) {
        Remboursement r = trouver(id);
        r.setTauxRetenue(data.tauxRetenue() == null ? BigDecimal.ZERO : data.tauxRetenue());
        r.setMotif(data.motif());
        calculer(r);
        return repo.save(r);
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
                r.getId(),
                p.getTypeReservation(),
                p.getMontant(),
                p.getDevise(),
                p.getMethodePaiement(),
                r.getStatut(),
                r.getMontantInitial(),
                r.getTauxRetenue(),
                r.getMontantRetenu(),
                r.getMontantRembourse(),
                r.getMotif(),
                r.getReferenceRemboursementPasserelle(),
                r.getDateCreation(),
                p.getReference()
        );
    }
}