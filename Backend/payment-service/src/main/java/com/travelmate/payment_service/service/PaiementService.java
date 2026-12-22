package com.travelmate.payment_service.service;

import com.travelmate.payment_service.client.ConfirmationVolRequest;
import com.travelmate.payment_service.client.ReservationVolClient;
import com.travelmate.payment_service.client.ReservationVolDto;
import com.travelmate.payment_service.dto.PaiementRequest;
import com.travelmate.payment_service.entity.Paiement;
import com.travelmate.payment_service.enums.StatutPaiement;
import com.travelmate.payment_service.enums.TypeReservation;
import com.travelmate.payment_service.producer.PaiementProducer;
import com.travelmate.payment_service.repository.PaiementRepository;
import com.travelmate.payment_service.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaiementService {

    private final PaiementRepository repo;
    private final ReservationVolClient reservationVolClient;
    private final PaiementProducer paiementProducer;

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
        ReservationVolDto reservation = reservationVolClient.lister("EN_ATTENTE").stream()
                .filter(x -> CurrentUser.id().equals(x.userId()))
                .filter(x -> !repo.existsByReservationId(x.id()))
                .max(Comparator.comparing(ReservationVolDto::id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Aucune réservation de vol à payer"));

        Paiement p = new Paiement();
        p.setUtilisateurId(CurrentUser.id());
        p.setReservationId(reservation.id());
        p.setReservationReference(reservation.reference());
        p.setTypeReservation(TypeReservation.VOL);
        p.setMontant(reservation.montantTotal());
        p.setDevise(r.devise() == null ? "EUR" : r.devise());
        p.setMethodePaiement(r.methodePaiement());
        p.setStatut(StatutPaiement.EN_ATTENTE);
        p.setReference("PAY-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());

        Paiement saved = repo.save(p);
        paiementProducer.envoyerNotification("Nouveau paiement : " + saved.getReference()
                + " (" + saved.getMontant() + " " + saved.getDevise() + ")");
        return saved;
    }

    @Transactional
    public Paiement confirmer() {
        Paiement p = repo.findTopByUtilisateurIdAndStatutOrderByDateCreationDesc(
                        CurrentUser.id(), StatutPaiement.EN_ATTENTE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Aucun paiement en attente"));
        p.setStatut(StatutPaiement.REUSSI);
        repo.saveAndFlush(p);
        reservationVolClient.confirmer(p.getReservationId(), new ConfirmationVolRequest(p.getId()));
        return p;
    }

    @Transactional
    public Paiement modifier(Long id, PaiementRequest r) {
        Paiement p = trouver(id);
        if (r.devise() != null) p.setDevise(r.devise());
        p.setMethodePaiement(r.methodePaiement());
        return repo.save(p);
    }

    public void supprimer(Long id) {
        trouver(id);
        repo.deleteById(id);
    }
}