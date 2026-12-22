package com.travelmate.destination_service.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UtilisateurIdentite(Long id, String prenom, String nom, String statut) {}