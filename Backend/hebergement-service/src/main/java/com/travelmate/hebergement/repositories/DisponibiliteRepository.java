package com.travelmate.hebergement.repositories;

import com.travelmate.hebergement.entities.Disponibilite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface DisponibiliteRepository extends JpaRepository<Disponibilite, Long> {
    Optional<Disponibilite> findByChambreIdAndDate(Long chambreId, LocalDate date);
}