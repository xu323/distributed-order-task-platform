package com.xu.taskplatform.dto;

import com.xu.taskplatform.common.enums.NotificationChannel;
import com.xu.taskplatform.common.enums.NotificationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationDto {
    private Long id;
    private String notificationId;
    private String taskId;
    private String orderId;
    private NotificationChannel channel;
    private NotificationStatus status;
    private String recipient;
    private String subject;
    private String content;
    private String errorMessage;
    private int attemptCount;
    private Instant createdAt;
    private Instant updatedAt;
}
