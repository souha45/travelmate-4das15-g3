package com.travelmate.hebergement.repositories;

import com.travelmate.hebergement.entities.Disponibilite;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface DisponibiliteRepository extends JpaRepository<Disponibilite, Long> {
    Optional<Disponibilite> findByChambreIdAndDate(Long chambreId, LocalDate date);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM Disponibilite d WHERE d.chambre.id = :chambreId AND d.date = :date")
    Optional<Disponibilite> findByChambreIdAndDateForUpdate(Long chambreId, LocalDate date);

    List<Disponibilite> findByChambreId(Long chambreId);
}