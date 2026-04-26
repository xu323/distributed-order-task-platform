package com.xu.taskplatform.entity;

import com.xu.taskplatform.common.enums.ReconciliationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "reconciliation_jobs",
        indexes = {
                @Index(name = "ix_reconciliation_jobs_target_date", columnList = "target_date"),
                @Index(name = "ix_reconciliation_jobs_status", columnList = "status")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReconciliationJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "job_id", nullable = false, unique = true, length = 64)
    private String jobId;

    @Column(name = "target_date", nullable = false)
    private LocalDate targetDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ReconciliationStatus status;

    @Column(name = "total_events")
    private Long totalEvents;

    @Column(name = "missing_events")
    private Long missingEvents;

    @Column(name = "pending_tasks")
    private Long pendingTasks;

    @Column(name = "failed_tasks")
    private Long failedTasks;

    @Column(name = "dead_letters")
    private Long deadLetters;

    @Column(name = "notification_failures")
    private Long notificationFailures;

    @Lob
    @Column(name = "report", columnDefinition = "TEXT")
    private String report;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
