package com.travelmate.transport.entity;

import com.travelmate.transport.entity.enums.StatutReservation;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;

@Document(collection = "reservations_transport")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReservationTransport {

    @Id
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private String id;

    private LocalDate dateDebut;
    private LocalDate dateFin;
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private double prixTotal;
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private StatutReservation statut;
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private String vehiculeId;

    // Identifiant du client (vient du token JWT de user-service)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Long userId;
}