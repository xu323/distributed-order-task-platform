# 監控設計

## 兩個 endpoint

| API | 內容 |
| --- | --- |
| `GET /api/monitoring/summary` | dashboard 用聚合指標 |
| `GET /api/monitoring/throughput` | 1h / 24h 計數 |

亦提供 Spring Actuator `/actuator/health` `/actuator/metrics`。

## summary 欄位

| 欄位 | 來源 |
| --- | --- |
| `totalEvents` | `event_inbox.count()` |
| `processedEvents` | `event_inbox.status=PROCESSED` |
| `duplicatedEvents` | `event_inbox.status=DUPLICATED` |
| `failedEvents` | `event_inbox.status=FAILED` |
| `pendingTasks` | `task_jobs.status=PENDING` |
| `runningTasks` | `task_jobs.status=RUNNING` |
| `successTasks` | `task_jobs.status=SUCCESS` |
| `failedTasks` | `task_jobs.status=FAILED` |
| `retryingTasks` | `task_jobs.status=RETRYING` |
| `deadLetterCount` | `dead_letter_messages.status=OPEN` |
| `averageProcessingTimeMs` | `task_attempts` 24h 內 SUCCESS 平均 duration |
| `notificationSuccessRate` | `notifications.status=SENT / total` |

## 設計取捨

- 全部走 SQL count，無需快取。表大時可加 `@Cacheable` 或寫入 `system_metrics`。
- 不依賴 RabbitMQ management plugin，避免外部 plugin 失效時 dashboard 失效。
- 平均處理時間是「task attempt success」維度，不含 ingest 階段。

## Throughput

```json
{
  "eventsLast1h":  120,
  "eventsLast24h": 2340,
  "totalTasks":    9876,
  "totalDeadLetters": 3
}
```

## 如何接 Prometheus

`management.endpoints.web.exposure.include` 已含 `prometheus`，加上 micrometer-registry-prometheus 即可。本專案保留 dependency 空間，未啟用以避免初學者啟動時看到太多噪音。

## Dashboard 建議

- Grafana：以 `/api/monitoring/summary` JSON 寫個 simple JSON datasource。
- 或者 Grafana Loki 看 application log。
