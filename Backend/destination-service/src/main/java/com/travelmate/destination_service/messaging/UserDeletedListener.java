package com.travelmate.destination_service.messaging;

import com.travelmate.destination_service.config.RabbitConfig;
import com.travelmate.destination_service.repository.FavoriRepository;
import com.travelmate.destination_service.service.AvisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class UserDeletedListener {

    private final AvisService avisService;
    private final FavoriRepository favoriRepository;

    @RabbitListener(queues = RabbitConfig.QUEUE_USER_DELETED)
    public void onUserDeleted(UserDeletedEvent event) {
        System.out.println("===========================");
        System.out.println(" UTILISATEUR SUPPRIMÉ : " + event.userId());
        System.out.println("===========================");
        favoriRepository.deleteByUtilisateurId(event.userId());   // supprime les favoris
        avisService.anonymiserAvisDe(event.userId());             // anonymise les avis + recalcule les notes
    }
}