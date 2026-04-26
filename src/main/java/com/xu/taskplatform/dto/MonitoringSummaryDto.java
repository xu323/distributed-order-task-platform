package com.xu.taskplatform.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MonitoringSummaryDto {
    private long totalEvents;
    private long processedEvents;
    private long duplicatedEvents;
    private long failedEvents;

    private long pendingTasks;
    private long runningTasks;
    private long successTasks;
    private long failedTasks;
    private long retryingTasks;
    private long deadLetterCount;

    private double averageProcessingTimeMs;
    private double notificationSuccessRate;
}
