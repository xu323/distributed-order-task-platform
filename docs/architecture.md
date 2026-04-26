# 架構文件

## 1. 全景圖

```
              ┌────────────────────────┐
              │ high-throughput-order-  │
              │ service                 │
              └──────────┬──────────────┘
                         │ publish (events)
                         ▼
                  ┌────────────────────┐
                  │ RabbitMQ           │
                  │ - exchange: topic  │
                  │ - retry exchange   │
                  │ - DLX exchange     │
                  └─────────┬──────────┘
                            │
        ┌───────────────────┴────────────────────┐
        │ distributed-order-task-platform        │
        │                                        │
        │  OrderEventConsumer (manual ack)       │
        │   └─► EventIngestService               │
        │         ├─ Redis SETNX idempotency     │
        │         ├─ MySQL event_inbox (uk)      │
        │         ├─ Mongo raw_event_logs        │
        │         └─ TaskOrchestrator            │
        │                ▼                       │
        │           TaskJob (PENDING)            │
        │                ▼                       │
        │      TaskDispatcher → ThreadPool       │
        │                ▼                       │
        │           TaskRunner                   │
        │            ├─ Redis Lock (task:<id>)   │
        │            ├─ TaskExecutor             │
        │            ├─ task_attempts (Mysql)    │
        │            ├─ Mongo execution log      │
        │            └─ retry / dead letter      │
        │                                        │
        │  Schedulers                            │
        │   - TaskRetryScheduler (5s)            │
        │   - DailyReconciliationScheduler       │
        │                                        │
        │  REST API (8081) + Swagger             │
        └────────────────────────────────────────┘
```

## 2. 模組分層

| Layer | Package | 說明 |
| --- | --- | --- |
| Controller | `controller` | REST endpoints |
| Service | `event`, `task`, `notification`, `reconciliation`, `monitoring`, `deadletter` | 業務邏輯 |
| Repository | `repository`, `repository.mongo` | JPA + Mongo |
| Entity | `entity` | MySQL 實體 |
| Document | `document` | MongoDB 文件 |
| DTO / Mapper | `dto`, `mapper` | API 輸出/MapStruct |
| Config | `config` | RabbitMQ / Redis / Async / OpenAPI |
| Exception | `exception` | 全域例外處理 |
| Idempotency / Lock | `idempotency`, `lock` | Redis SETNX、distributed lock |
| Scheduler | `scheduler` | 定時任務 |
| Common | `common` | enums、ApiResponse、ErrorCode |

## 3. 重要設計原則

- **Inbox pattern**：每個外部事件先寫進 `event_inbox` 表，不是直接執行業務邏輯，便於後續對帳。
- **雙層 idempotency**：Redis 為主（快），DB 為輔（耐久）。
- **任務可重試但不丟失**：失敗→重試→死信，不會從佇列消失而沒有紀錄。
- **每筆任務一個分散式鎖**：避免 retry scheduler + 手動 retry 同時執行。
- **資料庫寫入是 Source of Truth**：監控與對帳都從 MySQL 取，不依賴 RabbitMQ 內部 metric。

## 4. 為何是 8081

避免和 `high-throughput-order-service` 預設的 8080 衝突，方便兩個服務並存於同一機器測試。

## 5. 擴充點

- 把 `simulateFetchUpstreamSummary` 換成 RestTemplate / WebClient 真正呼叫上游。
- 把 mock notification 換成 SendGrid / Twilio。
- 加 OpenTelemetry：在 EventIngestService、TaskRunner 處加 trace span。
- 拆出 worker 成獨立 deployment：把 RabbitMQ listener 和 HTTP API 切成兩個 profile。
