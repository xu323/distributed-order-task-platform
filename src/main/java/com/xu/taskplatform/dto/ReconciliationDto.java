package com.xu.taskplatform.dto;

import com.xu.taskplatform.common.enums.ReconciliationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReconciliationDto {
    private Long id;
    private String jobId;
    private LocalDate targetDate;
    private ReconciliationStatus status;
    private Long totalEvents;
    private Long missingEvents;
    private Long pendingTasks;
    private Long failedTasks;
    private Long deadLetters;
    private Long notificationFailures;
    private String report;
    private Instant startedAt;
    private Instant finishedAt;
    private Instant createdAt;
}
