# Messaging / RabbitMQ 設計

## Topology

| 名稱 | 類型 | 用途 |
| --- | --- | --- |
| `order.events.exchange` | topic | 接收上游事件 |
| `order.events.retry`    | direct | 重試暫存區（TTL → 主 exchange） |
| `order.events.dlx`      | topic | 死信交換機 |

## Queues

每一條主 queue 都設定 `x-dead-letter-exchange = order.events.dlx` 與 `x-dead-letter-routing-key = <自身 routing key>`，因此「nack（requeue=false）」或 message TTL 到期後，會自動進到 DLX → DLQ。

| Queue | Routing Key | 對應事件 |
| --- | --- | --- |
| `order.created.queue`     | `order.created`     | 訂單成立 |
| `order.paid.queue`        | `order.paid`        | 訂單付款成功 |
| `order.cancelled.queue`   | `order.cancelled`   | 訂單取消 |
| `order.expired.queue`     | `order.expired`     | 訂單過期 |
| `inventory.deducted.queue`| `inventory.deducted`| 扣庫存成功 |
| `inventory.released.queue`| `inventory.released`| 庫存釋放 |
| `order.events.retry.queue`| `retry`             | 重試暫存 (TTL = `app.task.retry.initial-interval-ms`) |
| `order.events.dlq`        | `#`                 | 全 DLX 訊息歸結 |

## Consumer 設定

- `acknowledge-mode: manual`：完全自行 ack/nack，避免自動 retry 帶來不可預期的循環。
- `prefetch: 8`、`concurrency: 2~8`：依機器吞吐量調整。
- 每個 listener 拿到訊息後：
  - 成功 → `basicAck`
  - idempotency 命中（重複事件）→ 仍 ack（視為已處理）
  - 處理失敗 → `basicNack(requeue=false)` → 進 DLX

## 訊息格式

`OrderEventMessage`：

```json
{
  "eventId": "uuid",
  "eventType": "order.created",
  "orderId": "o-1",
  "userId": "u-1",
  "amount": 199.99,
  "quantity": 1,
  "productId": "SKU-1",
  "occurredAt": "2026-04-26T12:00:00Z",
  "attributes": { ... }
}
```

Header：`eventId`, `eventType`（用於 DLQ 紀錄與 reprocess 對照）。

## DLQ 流程

1. 主 queue 訊息因 `basicNack` / TTL 進 DLX。
2. `OrderEventConsumer.onDeadLetter` 收到後，呼叫 `DeadLetterService.recordFromMessage` 寫入 `dead_letter_messages` + `error_logs`。
3. ack 給 RabbitMQ（避免訊息循環不死）。
4. 由人工 / `/api/dead-letters/{dlId}/reprocess` 觸發重發回 `order.events.exchange`。

## 為何不用 Spring Retry

詳見 [research-notes.md §2](research-notes.md#2-rabbitmq-retry--dlq-設計選擇)。
