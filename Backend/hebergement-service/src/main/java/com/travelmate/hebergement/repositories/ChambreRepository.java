package com.travelmate.hebergement.repositories;

import com.travelmate.hebergement.entities.Chambre;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChambreRepository extends JpaRepository<Chambre, Long> {
    List<Chambre> findByHebergementId(Long hebergementId);
}