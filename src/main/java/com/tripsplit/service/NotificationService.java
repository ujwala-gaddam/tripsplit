package com.tripsplit.service;

import com.tripsplit.dto.response.NotificationResponse;
import com.tripsplit.entity.Notification;
import com.tripsplit.exception.ResourceNotFoundException;
import com.tripsplit.exception.UnauthorizedException;
import com.tripsplit.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    /**
     * Retrieves all notifications for the current user, ordered by creation date descending.
     */
    @Transactional(readOnly = true)
    public List<NotificationResponse> getNotifications(Long currentUserId) {
        log.debug("Fetching notifications for user: {}", currentUserId);

        List<Notification> notifications = notificationRepository.findByUserIdOrderByCreatedAtDesc(currentUserId);

        return notifications.stream()
                .map(this::toNotificationResponse)
                .collect(Collectors.toList());
    }

    /**
     * Marks a notification as read.
     */
    @Transactional
    public NotificationResponse markAsRead(Long notificationId, Long currentUserId) {
        log.debug("Marking notification {} as read for user: {}", notificationId, currentUserId);

        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", "id", notificationId));

        if (!notification.getUser().getId().equals(currentUserId)) {
            throw new UnauthorizedException("You do not have permission to modify this notification");
        }

        notification.setRead(true);
        Notification saved = notificationRepository.save(notification);

        return toNotificationResponse(saved);
    }

    /**
     * Deletes a notification by its ID.
     */
    @Transactional
    public void deleteNotification(Long notificationId, Long currentUserId) {
        log.debug("Deleting notification {} for user: {}", notificationId, currentUserId);

        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", "id", notificationId));

        if (!notification.getUser().getId().equals(currentUserId)) {
            throw new UnauthorizedException("You do not have permission to delete this notification");
        }

        notificationRepository.delete(notification);
    }

    /**
     * Converts a Notification entity to a NotificationResponse DTO.
     */
    private NotificationResponse toNotificationResponse(Notification notification) {
        return NotificationResponse.builder()
                .id(notification.getId())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .type(notification.getType().name())
                .isRead(notification.isRead())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}
