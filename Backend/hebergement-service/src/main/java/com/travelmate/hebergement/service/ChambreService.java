package com.travelmate.hebergement.service;

import com.travelmate.hebergement.dtos.ChambreMapper;
import com.travelmate.hebergement.dtos.ChambreRequest;
import com.travelmate.hebergement.dtos.ChambreResponse;
import com.travelmate.hebergement.entities.Chambre;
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
            throw new RuntimeException("Hébergement introuvable avec l'id " + hebergementId);
        }
        List<Chambre> chambres = chambreRepository.findAll().stream()
                .filter(c -> c.getHebergement().getId().equals(hebergementId))
                .toList();
        return chambres.stream()
                .map(mapper::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public ChambreResponse createChambre(Long hebergementId, ChambreRequest request) {
        var hebergement = hebergementRepository.findById(hebergementId)
                .orElseThrow(() -> new RuntimeException("Hébergement introuvable avec l'id " + hebergementId));
        CurrentUser.exigerProprietaireOuAdmin(hebergement.getPartenaireId());
        Chambre chambre = mapper.toEntity(request);
        chambre.setHebergement(hebergement);
        Chambre saved = chambreRepository.save(chambre);
        return mapper.toResponse(saved);
    }

    public ChambreResponse getChambreById(Long id) {
        Chambre chambre = chambreRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Chambre introuvable avec l'id " + id));
        return mapper.toResponse(chambre);
    }

    @Transactional
    public ChambreResponse updateChambre(Long id, ChambreRequest request) {
        Chambre chambre = chambreRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Chambre introuvable avec l'id " + id));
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
                .orElseThrow(() -> new RuntimeException("Chambre introuvable avec l'id " + id));
        CurrentUser.exigerProprietaireOuAdmin(chambre.getHebergement().getPartenaireId());
        chambreRepository.deleteById(id);
    }
}
