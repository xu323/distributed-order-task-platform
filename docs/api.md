# API 文件

> 完整可互動文件請開 Swagger UI：<http://localhost:8081/swagger-ui/index.html>。
> 本檔列出所有端點與範例。

## 統一回應格式

```json
{
  "success": true,
  "code": "OK",
  "message": "操作成功",
  "data": { ... },
  "timestamp": "2026-04-26T12:00:00Z"
}
```

錯誤時 `success=false`，`code` 對應 `ErrorCode` enum。

## 1. Health

### GET `/health`
回傳服務存活與版本。

## 2. Events

### GET `/api/events`
| query | 說明 |
| --- | --- |
| `status` | RECEIVED/PROCESSED/DUPLICATED/FAILED |
| `type` | ORDER_CREATED 等 |
| `page`, `size` | 分頁 |

### GET `/api/events/{id}`
查單一事件（依資料庫 PK）。

### POST `/api/events/simulate`
```json
{
  "eventType": "ORDER_CREATED",
  "eventId": "optional-uuid",
  "orderId": "o-1",
  "userId": "u-1",
  "amount": 199.99,
  "quantity": 1,
  "productId": "SKU-1"
}
```

## 3. Tasks

### GET `/api/tasks?status=...&page=...`

### GET `/api/tasks/{taskId}`

### POST `/api/tasks/{taskId}/run`
立即執行（會走 ThreadPool，需該任務不是 SUCCESS / RUNNING）。

### POST `/api/tasks/{taskId}/retry`
強制設為 RETRYING、`nextRunAt = now`，scheduler 下次掃會跑。

### POST `/api/tasks/{taskId}/cancel`
標記為 CANCELLED，後續 scheduler 不再選中。

## 4. Dead Letters

### GET `/api/dead-letters?status=OPEN`

### GET `/api/dead-letters/{dlId}`

### POST `/api/dead-letters/{dlId}/reprocess`
把 payload 重發回主 exchange 並標記為 REPROCESSED。

## 5. Notifications

### GET `/api/notifications?status=...`

### POST `/api/notifications/simulate-failure`
```json
{ "failureRate": 0.5 }
```
用於測試重試機制。`0.0~1.0`。

## 6. Reconciliation

### GET `/api/reconciliation/jobs`

### POST `/api/reconciliation/run?date=2026-04-25`
不帶 `date` 時預設「昨天」。

## 7. Monitoring

### GET `/api/monitoring/summary`
回傳：
```json
{
  "totalEvents": 100,
  "processedEvents": 80,
  "duplicatedEvents": 15,
  "failedEvents": 5,
  "pendingTasks": 3,
  "runningTasks": 1,
  "successTasks": 70,
  "failedTasks": 2,
  "retryingTasks": 4,
  "deadLetterCount": 1,
  "averageProcessingTimeMs": 123.4,
  "notificationSuccessRate": 0.9
}
```

### GET `/api/monitoring/throughput`
1h / 24h 累積。

## 8. Admin / Demo

### POST `/api/demo/seed?count=3`
建立 3 組 ORDER_CREATED → INVENTORY_DEDUCTED → ORDER_PAID 事件。

### POST `/api/demo/reset`
清空所有資料表（包含 Mongo collection）。**只在 dev 使用**。

### POST `/api/demo/publish-sample-events`
6 種事件各發一筆，用來驗 RabbitMQ 路由是否正確。

## 錯誤碼

定義於 `com.xu.taskplatform.common.ErrorCode`：

```
BAD_REQUEST / INTERNAL_ERROR / VALIDATION_FAILED / RESOURCE_NOT_FOUND
EVENT_NOT_FOUND / EVENT_DUPLICATE / EVENT_PAYLOAD_INVALID
TASK_NOT_FOUND / TASK_INVALID_STATE / TASK_LOCK_FAILED / TASK_EXECUTION_FAILED
DEAD_LETTER_NOT_FOUND / DEAD_LETTER_REPROCESS_FAILED
NOTIFICATION_NOT_FOUND / NOTIFICATION_DELIVERY_FAILED
RECONCILIATION_RUN_FAILED
```
