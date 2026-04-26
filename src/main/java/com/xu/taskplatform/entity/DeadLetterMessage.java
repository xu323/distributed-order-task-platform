package com.xu.taskplatform.entity;

import com.xu.taskplatform.common.enums.DeadLetterStatus;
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
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "dead_letter_messages",
        indexes = {
                @Index(name = "ix_dlm_status", columnList = "status"),
                @Index(name = "ix_dlm_event_type", columnList = "event_type"),
                @Index(name = "ix_dlm_received_at", columnList = "received_at")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeadLetterMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dl_id", nullable = false, unique = true, length = 64)
    private String dlId;

    @Column(name = "event_id", length = 64)
    private String eventId;

    @Column(name = "event_type", length = 32)
    private String eventType;

    @Column(name = "original_routing_key", length = 64)
    private String originalRoutingKey;

    @Column(name = "original_queue", length = 64)
    private String originalQueue;

    @Lob
    @Column(name = "payload", columnDefinition = "TEXT")
    private String payload;

    @Column(name = "failure_reason", length = 1000)
    private String failureReason;

    @Column(name = "attempt_count", nullable = false)
    @Builder.Default
    private int attemptCount = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private DeadLetterStatus status;

    @Column(name = "received_at")
    private Instant receivedAt;

    @Column(name = "reprocessed_at")
    private Instant reprocessedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;
}
