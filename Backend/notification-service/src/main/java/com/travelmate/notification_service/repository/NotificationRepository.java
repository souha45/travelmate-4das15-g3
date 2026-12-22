package com.travelmate.notification_service.repository;

import com.travelmate.notification_service.entity.Notification;
import com.travelmate.notification_service.enums.StatutNotification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByUserIdOrderByDateCreationDesc(Long userId);

    List<Notification> findByUserIdAndLueOrderByDateCreationDesc(Long userId, boolean lue);

    // Filtre par propriétaire : un utilisateur ne peut jamais atteindre la notification d'un autre
    Optional<Notification> findByIdAndUserId(Long id, Long userId);

    long countByUserIdAndLueFalse(Long userId);

    List<Notification> findAllByOrderByDateCreationDesc();

    List<Notification> findByStatutOrderByDateCreationDesc(StatutNotification statut);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE Notification n SET n.lue = true, n.dateLecture = :maintenant "
            + "WHERE n.userId = :userId AND n.lue = false")
    int marquerToutesLues(@Param("userId") Long userId, @Param("maintenant") LocalDateTime maintenant);

    boolean existsByEventId(String eventId);
}