package com.travelmate.payment_service.repository;

import com.travelmate.payment_service.entity.Remboursement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RemboursementRepository extends JpaRepository<Remboursement, Long> {

    // ✅ AJOUT : vérifie si un remboursement existe déjà pour ce paiement
    boolean existsByPaiementId(Long paiementId);

    @Query("SELECT r FROM Remboursement r JOIN FETCH r.paiement p " +
            "WHERE (:paiementId IS NULL OR p.id = :paiementId) " +
            "AND (:userId IS NULL OR p.utilisateurId = :userId) " +
            "ORDER BY r.dateCreation DESC")
    List<Remboursement> rechercher(@Param("paiementId") Long paiementId,
                                   @Param("userId") Long userId);
}