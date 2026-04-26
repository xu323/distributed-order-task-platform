package com.xu.taskplatform.dto;

import com.xu.taskplatform.common.enums.TaskStatus;
import com.xu.taskplatform.common.enums.TaskType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskDto {
    private Long id;
    private String taskId;
    private TaskType taskType;
    private TaskStatus status;
    private String eventId;
    private String orderId;
    private int attemptCount;
    private int maxAttempts;
    private String lastError;
    private Instant nextRunAt;
    private Instant startedAt;
    private Instant completedAt;
    private Instant createdAt;
    private Instant updatedAt;
}
