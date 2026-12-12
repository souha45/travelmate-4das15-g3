package com.travelmate.hebergement.repositories;

import com.travelmate.hebergement.entities.Hebergement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface HebergementRepository extends JpaRepository<Hebergement, Long> {
    List<Hebergement> findByPartenaireId(Long partenaireId);
}