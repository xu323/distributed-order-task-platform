-- =====================================================================
-- distributed-order-task-platform - 初始化 schema
-- =====================================================================

CREATE TABLE IF NOT EXISTS event_inbox (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id        VARCHAR(64) NOT NULL,
    event_type      VARCHAR(32) NOT NULL,
    order_id        VARCHAR(64),
    routing_key     VARCHAR(64),
    status          VARCHAR(16) NOT NULL,
    raw_log_id      VARCHAR(64),
    message         VARCHAR(1000),
    received_at     DATETIME(6) NOT NULL,
    updated_at      DATETIME(6),
    processed_at    DATETIME(6),
    CONSTRAINT uk_event_inbox_event_id UNIQUE (event_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX ix_event_inbox_status ON event_inbox(status);
CREATE INDEX ix_event_inbox_event_type ON event_inbox(event_type);
CREATE INDEX ix_event_inbox_received_at ON event_inbox(received_at);

CREATE TABLE IF NOT EXISTS task_jobs (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    task_id         VARCHAR(64) NOT NULL UNIQUE,
    task_type       VARCHAR(64) NOT NULL,
    status          VARCHAR(16) NOT NULL,
    event_id        VARCHAR(64),
    order_id        VARCHAR(64),
    payload         TEXT,
    attempt_count   INT NOT NULL DEFAULT 0,
    max_attempts    INT NOT NULL DEFAULT 3,
    last_error      VARCHAR(1000),
    next_run_at     DATETIME(6),
    started_at      DATETIME(6),
    completed_at    DATETIME(6),
    created_at      DATETIME(6) NOT NULL,
    updated_at      DATETIME(6),
    version         BIGINT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX ix_task_jobs_status ON task_jobs(status);
CREATE INDEX ix_task_jobs_type ON task_jobs(task_type);
CREATE INDEX ix_task_jobs_event_id ON task_jobs(event_id);
CREATE INDEX ix_task_jobs_order_id ON task_jobs(order_id);
CREATE INDEX ix_task_jobs_created_at ON task_jobs(created_at);

CREATE TABLE IF NOT EXISTS task_attempts (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    task_id         VARCHAR(64) NOT NULL,
    attempt_no      INT NOT NULL,
    result          VARCHAR(16) NOT NULL,
    error_message   VARCHAR(1000),
    started_at      DATETIME(6) NOT NULL,
    finished_at     DATETIME(6),
    duration_ms     BIGINT,
    worker_id       VARCHAR(64),
    created_at      DATETIME(6) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX ix_task_attempts_task_id ON task_attempts(task_id);
CREATE INDEX ix_task_attempts_started_at ON task_attempts(started_at);

CREATE TABLE IF NOT EXISTS notifications (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    notification_id   VARCHAR(64) NOT NULL UNIQUE,
    task_id           VARCHAR(64),
    order_id          VARCHAR(64),
    channel           VARCHAR(16) NOT NULL,
    status            VARCHAR(16) NOT NULL,
    recipient         VARCHAR(200),
    subject           VARCHAR(200),
    content           TEXT,
    log_id            VARCHAR(64),
    error_message     VARCHAR(500),
    attempt_count     INT NOT NULL DEFAULT 0,
    created_at        DATETIME(6) NOT NULL,
    updated_at        DATETIME(6)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX ix_notifications_task_id ON notifications(task_id);
CREATE INDEX ix_notifications_status ON notifications(status);
CREATE INDEX ix_notifications_channel ON notifications(channel);

CREATE TABLE IF NOT EXISTS reconciliation_jobs (
    id                     BIGINT AUTO_INCREMENT PRIMARY KEY,
    job_id                 VARCHAR(64) NOT NULL UNIQUE,
    target_date            DATE NOT NULL,
    status                 VARCHAR(16) NOT NULL,
    total_events           BIGINT,
    missing_events         BIGINT,
    pending_tasks          BIGINT,
    failed_tasks           BIGINT,
    dead_letters           BIGINT,
    notification_failures  BIGINT,
    report                 TEXT,
    started_at             DATETIME(6),
    finished_at            DATETIME(6),
    created_at             DATETIME(6) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX ix_reconciliation_jobs_target_date ON reconciliation_jobs(target_date);
CREATE INDEX ix_reconciliation_jobs_status ON reconciliation_jobs(status);

CREATE TABLE IF NOT EXISTS dead_letter_messages (
    id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    dl_id                 VARCHAR(64) NOT NULL UNIQUE,
    event_id              VARCHAR(64),
    event_type            VARCHAR(32),
    original_routing_key  VARCHAR(64),
    original_queue        VARCHAR(64),
    payload               TEXT,
    failure_reason        VARCHAR(1000),
    attempt_count         INT NOT NULL DEFAULT 0,
    status                VARCHAR(16) NOT NULL,
    received_at           DATETIME(6),
    reprocessed_at        DATETIME(6),
    created_at            DATETIME(6) NOT NULL,
    updated_at            DATETIME(6)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX ix_dlm_status ON dead_letter_messages(status);
CREATE INDEX ix_dlm_event_type ON dead_letter_messages(event_type);
CREATE INDEX ix_dlm_received_at ON dead_letter_messages(received_at);

CREATE TABLE IF NOT EXISTS worker_locks (
    lock_key      VARCHAR(128) NOT NULL PRIMARY KEY,
    worker_id     VARCHAR(64),
    expires_at    DATETIME(6),
    acquired_at   DATETIME(6) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS system_metrics (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    metric_name     VARCHAR(64) NOT NULL,
    metric_value    DOUBLE NOT NULL,
    dimensions      VARCHAR(200),
    recorded_at     DATETIME(6) NOT NULL,
    created_at      DATETIME(6) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX ix_system_metrics_recorded_at ON system_metrics(recorded_at);
CREATE INDEX ix_system_metrics_metric_name ON system_metrics(metric_name);
