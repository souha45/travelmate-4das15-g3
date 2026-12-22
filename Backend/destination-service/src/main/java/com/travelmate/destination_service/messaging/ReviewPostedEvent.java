package com.travelmate.destination_service.messaging;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ReviewPostedEvent(String avisId, String activiteId, String utilisateurId,
                                String nomUtilisateur, int note, String publieLe) {}