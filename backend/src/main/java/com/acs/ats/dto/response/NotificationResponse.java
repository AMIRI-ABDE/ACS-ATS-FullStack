package com.acs.ats.dto.response;

import com.acs.ats.enums.NotificationType;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class NotificationResponse {
    private Long id;
    private NotificationType type;
    private String message;
    private boolean read;
    private Long relatedEntityId;
    private String relatedEntityType;
    private LocalDateTime createdAt;
}
