package com.xu.taskplatform.dto;

import com.xu.taskplatform.common.enums.DeadLetterStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeadLetterDto {
    private Long id;
    private String dlId;
    private String eventId;
    private String eventType;
    private String originalRoutingKey;
    private String originalQueue;
    private String payload;
    private String failureReason;
    private int attemptCount;
    private DeadLetterStatus status;
    private Instant receivedAt;
    private Instant reprocessedAt;
}
