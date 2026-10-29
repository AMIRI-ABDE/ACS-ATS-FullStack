package com.acs.ats.service;

import com.acs.ats.dto.response.NotificationResponse;
import com.acs.ats.entity.Notification;
import com.acs.ats.entity.User;
import com.acs.ats.enums.NotificationType;
import com.acs.ats.exception.ResourceNotFoundException;
import com.acs.ats.repository.NotificationRepository;
import com.acs.ats.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/**
 * Service de notifications (EF-2.4).
 * Émet des notifications aux utilisateurs concernés à chaque étape clé.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public void notify(Long recipientId, NotificationType type, String message,
                       Long relatedEntityId, String relatedEntityType) {
        User recipient = userRepository.findById(recipientId)
                .orElseThrow(() -> new ResourceNotFoundException("User", recipientId));

        Notification notif = Notification.builder()
                .recipient(recipient)
                .type(type)
                .message(message)
                .relatedEntityId(relatedEntityId)
                .relatedEntityType(relatedEntityType)
                .build();
        notificationRepository.save(notif);
        log.info("Notification sent to user {}: {}", recipientId, type);
    }

    /** Notify all users with a given role. */
    public void notifyByRole(com.acs.ats.enums.Role role, NotificationType type,
                             String message, Long entityId, String entityType) {
        userRepository.findAll().stream()
                .filter(u -> u.getRole() == role && u.isActive())
                .forEach(u -> notify(u.getId(), type, message, entityId, entityType));
    }

    public Page<NotificationResponse> getForUser(Long userId, Pageable pageable) {
        return notificationRepository
                .findByRecipientIdOrderByCreatedAtDesc(userId, pageable)
                .map(this::toResponse);
    }

    public long countUnread(Long userId) {
        return notificationRepository.countByRecipientIdAndReadFalse(userId);
    }

    public void markAsRead(Long notificationId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", notificationId));
        n.setRead(true);
        notificationRepository.save(n);
    }

    private NotificationResponse toResponse(Notification n) {
        NotificationResponse r = new NotificationResponse();
        r.setId(n.getId());
        r.setType(n.getType());
        r.setMessage(n.getMessage());
        r.setRead(n.isRead());
        r.setRelatedEntityId(n.getRelatedEntityId());
        r.setRelatedEntityType(n.getRelatedEntityType());
        r.setCreatedAt(n.getCreatedAt());
        return r;
    }
}
