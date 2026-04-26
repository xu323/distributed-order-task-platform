package com.xu.taskplatform.dto;

import com.xu.taskplatform.common.enums.EventStatus;
import com.xu.taskplatform.common.enums.EventType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventDto {
    private Long id;
    private String eventId;
    private EventType eventType;
    private String orderId;
    private String routingKey;
    private EventStatus status;
    private String rawLogId;
    private String message;
    private Instant receivedAt;
    private Instant processedAt;
}
