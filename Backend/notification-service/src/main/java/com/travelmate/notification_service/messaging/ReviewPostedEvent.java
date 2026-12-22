package com.travelmate.notification_service.messaging;

public record ReviewPostedEvent(String avisId, String activiteId, String utilisateurId,
                                String nomUtilisateur, int note, String publieLe) {}
