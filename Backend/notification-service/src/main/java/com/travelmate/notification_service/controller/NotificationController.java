package com.travelmate.notification_service.controller;

import com.travelmate.notification_service.dto.*;
import com.travelmate.notification_service.enums.StatutNotification;
import com.travelmate.notification_service.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Notifications des utilisateurs")
public class NotificationController {

    private final NotificationService service;

    @PostMapping
    @Operation(summary = "Envoyer une notification à un utilisateur (ADMINISTRATEUR)",
            description = "Envoi manuel. Les notifications automatiques viendront des événements des autres services.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Notification créée"),
            @ApiResponse(responseCode = "400", description = "Données invalides"),
            @ApiResponse(responseCode = "401", description = "Non authentifié"),
            @ApiResponse(responseCode = "403", description = "Réservé à l'administrateur")
    })
    public ResponseEntity<NotificationResponse> creer(@Valid @RequestBody NotificationRequest request) {
        NotificationResponse created = service.creer(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "Lister MES notifications (filtre optionnel lue=true/false)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste, la plus récente en premier"),
            @ApiResponse(responseCode = "400", description = "Valeur de filtre invalide"),
            @ApiResponse(responseCode = "401", description = "Non authentifié")
    })
    public ResponseEntity<List<NotificationResponse>> lireMesNotifications(
            @Parameter(description = "true = lues, false = non lues") @RequestParam(required = false) Boolean lue) {
        return ResponseEntity.ok(service.lireMesNotifications(lue));
    }

    @GetMapping("/non-lues/count")
    @Operation(summary = "Nombre de mes notifications non lues (pastille du frontend)")
    public ResponseEntity<CompteurResponse> compterNonLues() {
        return ResponseEntity.ok(service.compterNonLues());
    }

    @GetMapping("/admin")
    @Operation(summary = "Supervision : toutes les notifications (ADMINISTRATEUR)",
            description = "Filtre optionnel par statut d'envoi, utile pour repérer les échecs")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste"),
            @ApiResponse(responseCode = "403", description = "Réservé à l'administrateur")
    })
    public ResponseEntity<List<NotificationResponse>> lireToutes(
            @RequestParam(required = false) StatutNotification statut) {
        return ResponseEntity.ok(service.lireToutes(statut));
    }

    @PutMapping("/lues")
    @Operation(summary = "Marquer toutes mes notifications comme lues")
    public ResponseEntity<MarquageResponse> marquerToutesLues() {
        return ResponseEntity.ok(service.marquerToutesLues());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une de mes notifications")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notification trouvée"),
            @ApiResponse(responseCode = "404", description = "Introuvable (ou appartient à un autre utilisateur)")
    })
    public ResponseEntity<NotificationResponse> lireParId(@PathVariable Long id) {
        return ResponseEntity.ok(service.lireParId(id));
    }

    @PutMapping("/{id}/lue")
    @Operation(summary = "Marquer une de mes notifications comme lue")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notification marquée comme lue"),
            @ApiResponse(responseCode = "404", description = "Introuvable (ou appartient à un autre utilisateur)")
    })
    public ResponseEntity<NotificationResponse> marquerLue(@PathVariable Long id) {
        return ResponseEntity.ok(service.marquerLue(id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une de mes notifications")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Supprimée"),
            @ApiResponse(responseCode = "404", description = "Introuvable (ou appartient à un autre utilisateur)")
    })
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        service.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}