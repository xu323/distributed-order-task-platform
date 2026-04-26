# 資料庫設計

## MySQL Schema (`task_platform`)

| Table | 用途 |
| --- | --- |
| `event_inbox` | 所有從 RabbitMQ 收到的事件（unique by `event_id`） |
| `task_jobs` | 內部任務主表（unique by `task_id`） |
| `task_attempts` | 每次任務執行的歷史紀錄 |
| `notifications` | 通知主表（mock 寄送結果） |
| `reconciliation_jobs` | 對帳結果 |
| `dead_letter_messages` | RabbitMQ DLQ 紀錄 |
| `worker_locks` | 預留 DB 層 lock（目前 Redis 為主） |
| `system_metrics` | 預留時序指標 |

## 關鍵欄位 / 索引

### `event_inbox`
- `event_id VARCHAR(64) UNIQUE` - idempotency 第二層防護。
- 索引：`status`, `event_type`, `received_at`。

### `task_jobs`
- `task_id` UNIQUE。
- `status` 索引：常用 `WHERE status = 'RETRYING' AND next_run_at <= now`。
- `version` 樂觀鎖（`@Version`）。
- `payload` 用 TEXT，避免事件 payload 過長。

### `task_attempts`
- 每 attempt 一筆，包含 `worker_id`, `duration_ms`，方便看慢查詢。

### `notifications`
- `notification_id` UNIQUE，外鍵概念對應 `task_id`（沒設真正 FK，避免跨服務遷移時阻塞）。

### `dead_letter_messages`
- `dl_id` UNIQUE。
- `original_routing_key` / `original_queue` - reprocess 用。
- `failure_reason` - 從 RabbitMQ `x-death` header 解析。

## MongoDB Collections (`task_platform_logs`)

| Collection | 內容 | 索引 |
| --- | --- | --- |
| `raw_event_logs` | 原始事件 payload（保留調試用） | `event_id`, `event_type`, `received_at` |
| `task_execution_logs` | 每次任務 attempt 詳情 | `task_id`, `recorded_at` |
| `error_logs` | DLQ / 全域錯誤紀錄 | `source`, `recorded_at` |
| `notification_payload_logs` | mock 通知內容（含 body） | `notification_id` |

選擇 Mongo 而不是 MySQL TEXT 欄位的原因：

- payload 可能不規則、欄位多變。
- 寫入吞吐遠高於 InnoDB row insert。
- 即使 Mongo 故障，主要 SQL 表也能繼續運作（dashboard / 對帳不依賴 Mongo）。

## Migration 工具

使用 Flyway。

- `V1__init_schema.sql`：所有表定義
- `V2__seed_demo_data.sql`：示範資料

新增 schema 變更請以 `V<n>__<desc>.sql` 加在 `src/main/resources/db/migration/`，**不要修改已 applied 的 migration**。

測試 profile（H2）關閉 Flyway，由 JPA `ddl-auto=create-drop` 直接建表。

## 索引設計原則

- 任何「狀態+時間」的查詢路徑（例如 retry scheduler）建立組合索引。
- 寫入熱門表（`event_inbox`, `task_attempts`）盡量少建多餘索引，避免 INSERT 變慢。
- 如資料量增長，考慮：
  - `event_inbox` partition by month
  - `task_attempts` archive job（保留 30 天，舊資料移到 cold storage）
