package com.travelmate.transport.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "avis")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Avis {

    @Id
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private String id;

    private String commentaire;
    private int note;
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private String vehiculeId;

    // Identifiant de l'auteur (vient du token JWT de user-service)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Long userId;
}