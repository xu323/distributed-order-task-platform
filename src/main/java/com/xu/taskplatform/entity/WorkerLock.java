package com.xu.taskplatform.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

/**
 * MySQL 第二層 lock 表 (Redis lock 為主，這個是備援/可觀測)。
 */
@Entity
@Table(name = "worker_locks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkerLock {

    @Id
    @Column(name = "lock_key", length = 128, nullable = false)
    private String lockKey;

    @Column(name = "worker_id", length = 64)
    private String workerId;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @CreationTimestamp
    @Column(name = "acquired_at", nullable = false, updatable = false)
    private Instant acquiredAt;
}
