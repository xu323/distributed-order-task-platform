# 任務引擎設計

## 任務狀態機

```
                    ┌──────────────┐
                    │  PENDING     │  (orchestrator 建立)
                    └──────┬───────┘
                           ▼
                    ┌──────────────┐
                    │  RUNNING     │  (取到 lock，executor 執行中)
                    └──────┬───────┘
              success  ▼      ▼  failure
                ┌──────────┐  ┌─────────────┐
                │ SUCCESS  │  │  RETRYING   │ ←─┐
                └──────────┘  └──────┬──────┘   │ scheduler 撈出
                                     │           │
                                attempt < max ───┘
                                     │
                                attempt >= max
                                     ▼
                              ┌─────────────┐
                              │ DEAD_LETTER │
                              └─────────────┘

任意狀態 (除 SUCCESS / DEAD_LETTER 外) → CANCELLED (人工取消)
```

## 任務類型

| TaskType | 觸發事件 | 說明 |
| --- | --- | --- |
| `SEND_ORDER_CREATED_NOTIFICATION` | order.created | 寄出訂單成立通知（mock email） |
| `SEND_PAYMENT_SUCCESS_NOTIFICATION` | order.paid | 寄出付款成功通知 |
| `SEND_ORDER_CANCELLED_NOTIFICATION` | order.cancelled | 寄出訂單取消通知 |
| `CREATE_SHIPPING_TASK` | order.paid | 模擬建立出貨單（log only） |
| `RELEASE_INVENTORY_COMPENSATION` | order.cancelled / order.expired | 模擬補償釋放庫存 |
| `INVENTORY_RELEASED_RECORD` | inventory.released | 紀錄庫存釋放 |
| `DAILY_ORDER_RECONCILIATION` | scheduler | 每日對帳（由 ReconciliationService 直接執行，目前未走 TaskJob） |
| `FAILED_EVENT_REPROCESS` | 預留 | 失敗事件批次重播 |

## 主要元件

| 元件 | 說明 |
| --- | --- |
| `TaskOrchestrator` | 將事件 → 一筆/多筆 `TaskJob` |
| `TaskDispatcher` | 把 taskId 丟到 `taskExecutor` ThreadPool |
| `TaskRunner` | 真正執行流程：lock → run → 紀錄 |
| `TaskExecutor` (interface) | 各個 task type 的實作，必須 idempotent |
| `TaskExecutorRegistry` | 啟動時掃描所有 `TaskExecutor` bean，依 `supports()` 索引 |
| `TaskRetryScheduler` | 每 5 秒掃 RETRYING 且 `nextRunAt <= now` 的任務 |

## Retry 策略

`AppProperties.task.retry`：

```
maxAttempts        = 3
initialIntervalMs  = 2000
multiplier         = 2.0
```

第 N 次失敗後：

```
nextRunAt = now + initialIntervalMs * multiplier^(N-1)
```

例如：第 1 次失敗 → +2s；第 2 次 → +4s；第 3 次失敗 → DEAD_LETTER。

## ThreadPool 設定

```yaml
app.task.pool:
  core-size: 4
  max-size: 16
  queue-capacity: 200
  thread-name-prefix: task-worker-
```

`RejectedExecutionHandler = CallerRunsPolicy`：滿載時讓呼叫者跑，達到 back-pressure。

## 並發保護

- 每個 task 取 Redis lock：`lock:task:<taskId>`，TTL = `app.lock.task-ttl-seconds`。
- JPA `@Version` 在 `TaskJob`，避免兩個 thread 並寫同一 row。

## 為何 retry 不直接交給 RabbitMQ

詳見 [research-notes.md](research-notes.md)。簡而言之：在業務層 retry 的可觀測性與排程彈性都比 broker 層高。
