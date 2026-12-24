package com.travelmate.hebergement.service;

import com.travelmate.hebergement.dtos.ChambreMapper;
import com.travelmate.hebergement.dtos.ChambreRequest;
import com.travelmate.hebergement.dtos.ChambreResponse;
import com.travelmate.hebergement.entities.Chambre;
import com.travelmate.hebergement.exception.BusinessException;
import com.travelmate.hebergement.exception.ResourceNotFoundException;
import com.travelmate.hebergement.repositories.ChambreRepository;
import com.travelmate.hebergement.repositories.HebergementRepository;
import com.travelmate.hebergement.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChambreService {

    private final ChambreRepository chambreRepository;
    private final HebergementRepository hebergementRepository;
    private final ChambreMapper mapper;

    public List<ChambreResponse> getChambresByHebergement(Long hebergementId) {
        if (!hebergementRepository.existsById(hebergementId)) {
            throw new ResourceNotFoundException("Hébergement introuvable avec l'id " + hebergementId);
        }
        List<Chambre> chambres = chambreRepository.findByHebergementId(hebergementId);
        return chambres.stream()
                .map(mapper::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public ChambreResponse createChambre(Long hebergementId, ChambreRequest request) {
        var hebergement = hebergementRepository.findById(hebergementId)
                .orElseThrow(() -> new ResourceNotFoundException("Hébergement introuvable avec l'id " + hebergementId));
        CurrentUser.exigerProprietaireOuAdmin(hebergement.getPartenaireId());

        // Validations business rules
        if (request.getPrixParNuit() == null || request.getPrixParNuit().compareTo(java.math.BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Le prix par nuit doit être supérieur à 0");
        }
        if (request.getNombreTotal() == null || request.getNombreTotal() <= 0) {
            throw new BusinessException("Le nombre total de chambres doit être supérieur à 0");
        }
        if (request.getCapacite() == null || request.getCapacite() <= 0) {
            throw new BusinessException("La capacité doit être supérieure à 0");
        }
        if (request.getCapacite() > request.getNombreTotal()) {
            throw new BusinessException("La capacité ne peut pas dépasser le nombre total de chambres");
        }

        Chambre chambre = mapper.toEntity(request);
        chambre.setHebergement(hebergement);
        Chambre saved = chambreRepository.save(chambre);
        return mapper.toResponse(saved);
    }

    public ChambreResponse getChambreById(Long id) {
        Chambre chambre = chambreRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Chambre introuvable avec l'id " + id));
        return mapper.toResponse(chambre);
    }

    @Transactional
    public ChambreResponse updateChambre(Long id, ChambreRequest request) {
        Chambre chambre = chambreRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Chambre introuvable avec l'id " + id));
        CurrentUser.exigerProprietaireOuAdmin(chambre.getHebergement().getPartenaireId());
        chambre.setType(request.getType());
        chambre.setCapacite(request.getCapacite());
        chambre.setPrixParNuit(request.getPrixParNuit());
        chambre.setNombreTotal(request.getNombreTotal());
        chambre.setDescription(request.getDescription());
        Chambre saved = chambreRepository.save(chambre);
        return mapper.toResponse(saved);
    }

    @Transactional
    public void deleteChambre(Long id) {
        Chambre chambre = chambreRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Chambre introuvable avec l'id " + id));
        CurrentUser.exigerProprietaireOuAdmin(chambre.getHebergement().getPartenaireId());
        chambreRepository.deleteById(id);
    }
}
