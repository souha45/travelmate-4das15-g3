package com.travelmate.hebergement.service;


import com.travelmate.hebergement.dtos.EquipementResponse;
import com.travelmate.hebergement.dtos.HebergementMapper;
import com.travelmate.hebergement.dtos.HebergementRequest;
import com.travelmate.hebergement.dtos.HebergementResponse;
import com.travelmate.hebergement.entities.Equipement;
import com.travelmate.hebergement.entities.Hebergement;
import com.travelmate.hebergement.enums.TypeHebergement;
import com.travelmate.hebergement.repositories.EquipementRepository;
import com.travelmate.hebergement.repositories.HebergementRepository;
import com.travelmate.hebergement.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
public class HebergementService {


    private final HebergementRepository repository;
    private final HebergementMapper mapper;
    private final EquipementRepository equipementRepository;
    private final VerificationUtilisateurService verificationUtilisateurService;


    public List<HebergementResponse> getAll() {
        return repository.findAll().stream()
                .map(mapper::toResponse)
                .collect(Collectors.toList());
    }


    public List<HebergementResponse> getMesHebergements() {
        Long partenaireId = CurrentUser.id();
        return repository.findByPartenaireId(partenaireId).stream()
                .map(mapper::toResponse)
                .collect(Collectors.toList());
    }


    @Transactional
    public HebergementResponse create(HebergementRequest request) {
        Long partenaireId = CurrentUser.id();
        CurrentUser.exigerTypeHotel();
        verificationUtilisateurService.verifierPartenaireActif(partenaireId);


        // Validations des données
        if (request.getNom() == null || request.getNom().trim().isEmpty()) {
            throw new RuntimeException("Le nom de l'hébergement est obligatoire");
        }
        if (request.getAdresse() == null || request.getAdresse().trim().isEmpty()) {
            throw new RuntimeException("L'adresse de l'hébergement est obligatoire");
        }
        if (request.getEtoiles() == null || request.getEtoiles() < 1 || request.getEtoiles() > 5) {
            throw new RuntimeException("Le nombre d'étoiles doit être entre 1 et 5");
        }
        if (request.getType() == null || !Arrays.asList(TypeHebergement.values()).contains(request.getType())) {
            throw new RuntimeException("Le type d'hébergement est invalide (HOTEL, APPARTEMENT, CHAMBRE_HOTE, AUBERGE, VILLA)");
        }


        Hebergement hebergement = mapper.toEntity(request);
        hebergement.setPartenaireId(partenaireId);
        Hebergement saved = repository.save(hebergement);
        return mapper.toResponse(saved);
    }


    public HebergementResponse getById(Long id) {
        Hebergement hebergement = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Hébergement introuvable avec l'id " + id));
        return mapper.toResponse(hebergement);
    }


    @Transactional
    public HebergementResponse update(Long id, HebergementRequest request) {
        Hebergement existing = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Hébergement introuvable avec l'id " + id));
        CurrentUser.exigerProprietaireOuAdmin(existing.getPartenaireId());
        existing.setNom(request.getNom());
        existing.setType(request.getType());
        existing.setDescription(request.getDescription());
        existing.setAdresse(request.getAdresse());
        existing.setVille(request.getVille());
        existing.setPays(request.getPays());
        existing.setLatitude(request.getLatitude());
        existing.setLongitude(request.getLongitude());
        existing.setEtoiles(request.getEtoiles());
        Hebergement saved = repository.save(existing);
        return mapper.toResponse(saved);
    }


    @Transactional
    public void delete(Long id) {
        Hebergement hebergement = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Hébergement introuvable avec l'id " + id));
        CurrentUser.exigerProprietaireOuAdmin(hebergement.getPartenaireId());
        repository.deleteById(id);
    }


    @Transactional
    public HebergementResponse addEquipement(Long hebergementId, Long equipementId) {
        Hebergement hebergement = repository.findById(hebergementId)
                .orElseThrow(() -> new RuntimeException("Hébergement introuvable avec l'id " + hebergementId));
        CurrentUser.exigerProprietaireOuAdmin(hebergement.getPartenaireId());
        Equipement equipement = equipementRepository.findById(equipementId)
                .orElseThrow(() -> new RuntimeException("Equipement introuvable avec l'id " + equipementId));
        hebergement.getEquipements().add(equipement);
        Hebergement saved = repository.save(hebergement);
        return mapper.toResponse(saved);
    }


    @Transactional
    public HebergementResponse removeEquipement(Long hebergementId, Long equipementId) {
        Hebergement hebergement = repository.findById(hebergementId)
                .orElseThrow(() -> new RuntimeException("Hébergement introuvable avec l'id " + hebergementId));
        CurrentUser.exigerProprietaireOuAdmin(hebergement.getPartenaireId());
        Equipement equipement = equipementRepository.findById(equipementId)
                .orElseThrow(() -> new RuntimeException("Equipement introuvable avec l'id " + equipementId));
        hebergement.getEquipements().remove(equipement);
        Hebergement saved = repository.save(hebergement);
        return mapper.toResponse(saved);
    }


    public Set<EquipementResponse> getEquipements(Long hebergementId) {
        Hebergement hebergement = repository.findById(hebergementId)
                .orElseThrow(() -> new RuntimeException("Hébergement introuvable avec l'id " + hebergementId));
        return hebergement.getEquipements().stream()
                .map(this::toEquipementResponse)
                .collect(Collectors.toSet());
    }


    private EquipementResponse toEquipementResponse(Equipement equipement) {
        EquipementResponse response = new EquipementResponse();
        response.setId(equipement.getId());
        response.setNom(equipement.getNom());
        response.setIcone(equipement.getIcone());
        return response;
    }
}
