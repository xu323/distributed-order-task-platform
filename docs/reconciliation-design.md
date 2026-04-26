# 對帳設計

## 目標

每天比對「上游 high-throughput-order-service 認為當天有多少訂單事件」與「本系統實際收到 / 處理多少」，偵測：

- 缺少事件（broker / network 丟失）
- 任務未完成（PENDING / RETRYING）
- 任務失敗或進入 DLQ
- 通知失敗

## 流程

```
DailyReconciliationScheduler (cron 02:30 UTC)
   │
   ▼
ReconciliationService.run(targetDate=yesterday)
   │
   ├── 統計：
   │     - eventInboxRepo.countSince(date)
   │     - taskJobRepo.countByStatus(PENDING/RETRYING/FAILED/DEAD_LETTER)
   │     - deadLetterRepo.countByStatus(OPEN)
   │     - notificationRepo.countByStatus(FAILED)
   │
   ├── 模擬呼叫上游摘要：
   │     simulateFetchUpstreamSummary(date)
   │     → 目前直接回傳本系統事件數（demo 用）
   │     → 正式應該打 high-throughput-order-service /api/orders/daily-summary
   │
   └── 寫入 reconciliation_jobs
         status=SUCCESS, report=Markdown 文字
```

## 模擬與真實之差

`simulateFetchUpstreamSummary(targetDate)` 故意直接回傳本系統事件數，因此 `missingEvents = 0`。

正式環境請替換為：

```java
ReconciliationSummary summary = upstreamClient.dailySummary(targetDate);
long upstreamCount = summary.getOrderEventCount();
```

並加上重試 / timeout / 失敗時改 status=FAILED。

## 報告格式

```markdown
# 對帳報告 2026-04-25

- 上游回傳事件數量: 1024
- 本系統收到事件: 1023
- 缺少事件 (上游 - 本系統): 1
- 待處理/重試任務: 5
- 失敗或死信任務: 1
- 開啟中死信訊息: 1
- 通知失敗筆數: 0
```

寫入 `reconciliation_jobs.report`，可由 API 取出顯示。

## 手動觸發

```powershell
Invoke-RestMethod "http://localhost:8081/api/reconciliation/run?date=2026-04-25" -Method POST
```

## 未來擴充

- 對帳結果發 Slack / Email 警示。
- 同步建立 `FAILED_EVENT_REPROCESS` 任務，自動補事件。
- 對帳細項：每個 orderId 比對狀態（更精細，需要上游也提供 by-order summary）。
