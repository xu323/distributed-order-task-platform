# Idempotency 設計

## 為什麼一定要做？

訊息系統（RabbitMQ / Kafka）為了不丟訊息，預設 at-least-once：consumer crash、TCP 中斷、broker 內部 redeliver 都可能讓同一個事件送到 consumer 多次。

如果消費端對處理結果沒做去重，會出現：

- 通知寄兩次
- 庫存扣兩次
- 對帳數字不一致

## 雙層防護

| Layer | 機制 | 失效情況 |
| --- | --- | --- |
| 1 | Redis SETNX (`idem:event:<eventId>`) TTL = 24h | Redis 重啟、key 提前過期 |
| 2 | MySQL `event_inbox.event_id` UNIQUE | 上層已濾掉 99% 流量，DB 是最後防線 |

兩層都通過才會建立 TaskJob。

## 流程

```
event message arrives
  │
  ▼
IdempotencyService.tryAcquire(eventId)
  ├── true  → 繼續：寫 inbox + raw log + create tasks
  └── false → 標記 DUPLICATED，ack 訊息（不要重發）

寫 inbox 時若觸發 DataIntegrityViolationException
  → 視為 DUPLICATED（保險起見）
```

## TTL 該設多久？

`app.idempotency.ttl-seconds = 86400`（24 小時）

選擇理由：

- TTL 太短 → 可能漏濾真正的重複（e.g. 隔天 redelivery）。
- TTL 太長 → Redis 記憶體浪費，且 deletion 高峰期可能爆掉。

24h 對應「上游最多保留 24h 的訊息重送策略」這個合理上限。

## 失敗回滾？

目前選擇：**處理失敗時呼叫 `idempotencyService.release(eventId)`**，讓事件能再次被處理。

權衡：

- 釋放 → 重複事件可能在第 1 次成功之後又執行 1 次 → 違反 idempotency。但業務 executor 自己也是 idempotent（寫 unique 欄位 / upsert），不會出大問題。
- 不釋放 → 處理失敗的事件再也進不來，需要靠人工從 DLQ reprocess。

我們選了「釋放」，主要因為 DLQ 處理動作仍能撈到完整 payload 重發，雙保險。

## 為什麼 eventId 必須由上游帶？

如果由 consumer 端「依訊息內容雜湊」來生成 idempotency key，會錯過「重發但 payload 一樣」的情境（hash 一樣 → 視為重複，正確）；但若上游邏輯本來就會發兩次內容相同的事件（合法），就會被誤殺。

讓上游傳 `eventId` 是業界標準（例如 Stripe webhook）。

## 對帳

`/api/monitoring/summary` 的 `duplicatedEvents` 欄位 = `event_inbox.status = DUPLICATED` 的數量，可作為 idempotency 命中率指標。
