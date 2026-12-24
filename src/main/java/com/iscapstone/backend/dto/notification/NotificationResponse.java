package com.iscapstone.backend.dto.notification;

import com.iscapstone.backend.entity.Notification;
import com.iscapstone.backend.entity.NotificationType;
import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        String title,
        String message,
        NotificationType type,
        boolean read,
        String relatedEntityId,
        Instant createdAt
) {
    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(
                n.getId(),
                n.getTitle(),
                n.getMessage(),
                n.getType(),
                n.isRead(),
                n.getRelatedEntityId(),
                n.getCreatedAt()
        );
    }
}
