package com.travelmate.payment_service.service;

import com.travelmate.payment_service.dto.FactureRequest;
import com.travelmate.payment_service.entity.Facture;
import com.travelmate.payment_service.entity.LigneFacture;
import com.travelmate.payment_service.entity.Paiement;
import com.travelmate.payment_service.enums.StatutPaiement;
import com.travelmate.payment_service.producer.PaiementProducer;
import com.travelmate.payment_service.repository.FactureRepository;
import com.travelmate.payment_service.repository.PaiementRepository;
import com.travelmate.payment_service.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FactureService {

    private final FactureRepository factureRepo;
    private final PaiementRepository paiementRepo;
    private final PaiementProducer paiementProducer;

    @Value("${payment.tva-rate:0.19}")
    private BigDecimal tvaRate;

    public List<Facture> rechercher(Long utilisateurId) {
        if (CurrentUser.isAdmin()) {
            return utilisateurId == null
                    ? factureRepo.findAll()
                    : factureRepo.findByUtilisateur(utilisateurId);
        }
        return factureRepo.findByUtilisateur(CurrentUser.id());
    }

    public Facture trouver(Long id) {
        Facture f = factureRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Facture introuvable"));
        CurrentUser.exigerProprietaireOuAdmin(f.getPaiement().getUtilisateurId());
        return f;
    }

    @Transactional
    public Facture creer(FactureRequest r) {
        Paiement p = paiementRepo.findByReservationId(r.reservationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Aucun paiement pour cette réservation"));
        CurrentUser.exigerProprietaireOuAdmin(p.getUtilisateurId());

        if (p.getStatut() != StatutPaiement.REUSSI) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le paiement doit être REUSSI pour facturer (statut : " + p.getStatut() + ")");
        }
        if (factureRepo.existsByPaiementId(p.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cette réservation a déjà une facture");
        }

        Facture f = new Facture();
        f.setPaiement(p);
        f.setNumeroFacture("FAC-" + Year.now() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        f.setStatut(r.statut() == null ? f.getStatut() : r.statut());
        f.setDateEmission(LocalDateTime.now());
        remplacerLignes(f, r.lignes());
        calculerTotaux(f);

        if (f.getMontantTtc().compareTo(p.getMontant()) != 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le montant TTC de la facture (" + f.getMontantTtc()
                            + ") ne correspond pas au montant du paiement (" + p.getMontant() + ")");
        }

        Facture saved = factureRepo.save(f);
        notifier("Nouvelle facture : " + saved.getNumeroFacture()
                + " (" + saved.getMontantTtc() + ")");
        return saved;
    }

    @Transactional
    public Facture modifier(Long id, FactureRequest r) {
        Facture f = trouver(id);
        if (r.statut() != null) f.setStatut(r.statut());
        remplacerLignes(f, r.lignes());
        calculerTotaux(f);
        return factureRepo.save(f);
    }

    public void supprimer(Long id) {
        trouver(id);
        factureRepo.deleteById(id);
    }

    private void remplacerLignes(Facture f, List<FactureRequest.LigneRequest> nouvelles) {
        f.getLignes().clear();
        for (FactureRequest.LigneRequest l : nouvelles) {
            LigneFacture ligne = new LigneFacture();
            ligne.setDesignation(l.designation());
            ligne.setQuantite(l.quantite());
            ligne.setPrixUnitaire(l.prixUnitaire());
            f.ajouterLigne(ligne);
        }
    }

    private void calculerTotaux(Facture f) {
        BigDecimal ttc = f.getLignes().stream()
                .map(LigneFacture::getSousTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal ht = ttc.divide(BigDecimal.ONE.add(tvaRate), 2, RoundingMode.HALF_UP);
        f.setMontantTtc(ttc);
        f.setMontantHt(ht);
        f.setMontantTva(ttc.subtract(ht));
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