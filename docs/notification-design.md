# Notification 設計（Mock）

## 範圍

此服務不直接寄信 / 發 SMS / call webhook，但完整模擬：

- 三種 channel：`EMAIL`, `SMS`, `WEBHOOK`
- 寫入 MySQL `notifications` 主表
- 寫入 MongoDB `notification_payload_logs` 完整內容
- 可控失敗率（`/api/notifications/simulate-failure`）
- 失敗時 throws `BusinessException`，由 TaskRunner 捕捉 → 進入 retry / DLQ 流程

## 為何要 mock 而不是真寄

1. 測試環境不應該真的寄信給使用者。
2. 通知通道後續通常會換 SaaS（SendGrid/Twilio）。把它隔離在 `NotificationService` 後，未來只需要替換實作。

## 程式結構

```
NotificationTaskExecutor (abstract)
 ├─ OrderCreatedNotification        (subject/content 客製)
 ├─ PaymentSuccessNotification
 └─ OrderCancelledNotification

每個 executor 都呼叫 NotificationService.send(channel, taskId, orderId, recipient, subject, content)
```

`NotificationService.send` 流程：

1. 建立 `Notification`（PENDING）→ 存 MySQL。
2. 紀錄 `NotificationPayloadLog` → 存 Mongo。
3. 依 failureRate 決定 SENT 或 FAILED。
4. FAILED 時 throw → TaskRunner 接到並走 retry。

## 失敗注入

`AppProperties.notification.failureRate` (`0.0~1.0`)：

- 0.0：永不失敗。
- 1.0：必失敗。
- 0.3：每筆有 30% 機率失敗（用 ThreadLocalRandom）。

由 `POST /api/notifications/simulate-failure` 動態調整。

## 退路：通知失敗 vs 任務失敗

兩者連動：通知失敗 → 任務 attempt 失敗 → retry → DEAD_LETTER（如果一直失敗）。

`Notification.attemptCount` 目前只記第一次，後續可改為「每次 retry 各 increment」。

## 未來擴充

- 將 channel 與 subject/content 模板抽到 DB（`notification_templates`）。
- 加入 user-level opt-out（不寄）。
- 真正接 SaaS：在 `NotificationService.send` 內依 channel 切換實作。
