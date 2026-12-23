package com.travelmate.transport.entity;

import com.travelmate.transport.entity.enums.CategorieVehicule;
import com.travelmate.transport.entity.enums.StatutVehicule;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "vehicules")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Vehicule {

    @Id
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private String id;

    private String marque;
    private String modele;
    private String immatriculation;
    private int nombrePlaces;
    @Positive(message = "Le prix par jour doit être supérieur à 0")
    private double prixParJour;
    private CategorieVehicule categorie;
    private StatutVehicule statut;

    // Identifiant du partenaire propriétaire (vient du token JWT de user-service)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Long partenaireId;
}