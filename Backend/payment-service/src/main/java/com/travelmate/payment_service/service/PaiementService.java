package com.travelmate.payment_service.service;

import com.travelmate.payment_service.dto.PaiementRequest;
import com.travelmate.payment_service.entity.Paiement;
import com.travelmate.payment_service.enums.StatutPaiement;
import com.travelmate.payment_service.repository.PaiementRepository;
import com.travelmate.payment_service.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaiementService {

    private final PaiementRepository repo;
    private final JdbcTemplate jdbc;

    public List<Paiement> rechercher(Long utilisateurId, StatutPaiement statut) {
        Long uid = CurrentUser.isAdmin() ? utilisateurId : CurrentUser.id();
        return repo.rechercher(uid, statut);
    }

    public Paiement trouver(Long id) {
        Paiement p = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Paiement introuvable"));
        CurrentUser.exigerProprietaireOuAdmin(p.getUtilisateurId());
        return p;
    }

    public Paiement trouverParReference(String reference) {
        Paiement p = repo.findByReference(reference)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Paiement introuvable"));
        CurrentUser.exigerProprietaireOuAdmin(p.getUtilisateurId());
        return p;
    }

    @Transactional
    public Paiement creer(PaiementRequest r) {
        Paiement p = new Paiement();                       // id = auto-increment
        p.setUtilisateurId(CurrentUser.id());              // JWT

        // reservationId auto via séquence PostgreSQL
        Long nextVal = jdbc.queryForObject("SELECT nextval('reservation_id_seq')", Long.class);
        p.setReservationId(nextVal);

        // reservationReference auto (RES-YYYYMMDD-XXXXXXXX)
        p.setReservationReference("RES-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());

        // reference auto (PAY-YYYYMMDD-XXXXXXXX)
        p.setReference("PAY-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());

        p.setTypeReservation(r.typeReservation());
        p.setMontant(r.montant());
        p.setDevise(r.devise() == null ? "EUR" : r.devise());
        p.setMethodePaiement(r.methodePaiement());
        p.setStatut(StatutPaiement.EN_ATTENTE);

        return repo.save(p);
    }

    @Transactional
    public Paiement modifier(Long id, PaiementRequest r) {
        Paiement p = trouver(id);
        p.setTypeReservation(r.typeReservation());
        p.setMontant(r.montant());
        if (r.devise() != null) p.setDevise(r.devise());
        p.setMethodePaiement(r.methodePaiement());
        return repo.save(p);
    }

    public void supprimer(Long id) {
        trouver(id);
        repo.deleteById(id);
    }
}