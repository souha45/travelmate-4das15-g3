package com.travelmate.hebergement.dtos;

import com.travelmate.hebergement.enums.TypeHebergement;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class HebergementRequest {

    @NotBlank(message = "Le nom est obligatoire")
    private String nom;

    @NotNull(message = "Le type est obligatoire")
    private TypeHebergement type;

    private String description;

    @NotBlank(message = "L'adresse est obligatoire")
    private String adresse;

    private String ville;
    private String pays;
    private Double latitude;
    private Double longitude;

    @NotNull(message = "Le nombre d'étoiles est obligatoire")
    @Min(value = 1, message = "Le nombre d'étoiles doit être au moins 1")
    @Max(value = 5, message = "Le nombre d'étoiles ne peut pas dépasser 5")
    private Integer etoiles;
}