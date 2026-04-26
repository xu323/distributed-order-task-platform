package com.xu.taskplatform.entity;

import com.xu.taskplatform.common.enums.EventStatus;
import com.xu.taskplatform.common.enums.EventType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

/**
 * 事件 inbox：所有從 RabbitMQ 消費到的事件都先入庫，以 eventId 做唯一性保護。
 */
@Entity
@Table(name = "event_inbox",
        uniqueConstraints = @UniqueConstraint(name = "uk_event_inbox_event_id", columnNames = "event_id"),
        indexes = {
                @Index(name = "ix_event_inbox_status", columnList = "status"),
                @Index(name = "ix_event_inbox_event_type", columnList = "event_type"),
                @Index(name = "ix_event_inbox_received_at", columnList = "received_at")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventInbox {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, length = 64)
    private String eventId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 32)
    private EventType eventType;

    @Column(name = "order_id", length = 64)
    private String orderId;

    @Column(name = "routing_key", length = 64)
    private String routingKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private EventStatus status;

    @Column(name = "raw_log_id", length = 64)
    private String rawLogId;

    @Column(length = 1000)
    private String message;

    @CreationTimestamp
    @Column(name = "received_at", nullable = false, updatable = false)
    private Instant receivedAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "processed_at")
    private Instant processedAt;
}
