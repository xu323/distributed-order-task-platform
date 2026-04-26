# Project Guide（入門 / 開發指南）

> 給「想看懂、想改、想擴充」這個專案的人。

## 1. 程式碼地圖

```
src/main/java/com/xu/taskplatform/
├─ TaskPlatformApplication.java       # 啟動類
├─ common/                            # ApiResponse, ErrorCode, enums
│   └─ enums/                         # EventType, TaskStatus, ...
├─ config/                            # AppProperties, RabbitMqConfig, RedisConfig, AsyncConfig
├─ controller/                        # REST endpoints
├─ document/                          # MongoDB documents
├─ dto/                               # API 請求 / 回應 / 訊息結構
├─ entity/                            # MySQL JPA entities
├─ event/                             # OrderEventConsumer, EventIngestService, OrderEventProducer
├─ exception/                         # GlobalExceptionHandler, BusinessException
├─ idempotency/                       # IdempotencyService (Redis SETNX)
├─ lock/                              # RedisLockService (Redis distributed lock)
├─ mapper/                            # MapStruct mappers
├─ monitoring/                        # MonitoringService
├─ notification/                      # NotificationService (mock)
├─ reconciliation/                    # ReconciliationService
├─ repository/                        # JPA repositories
│   └─ mongo/                         # MongoDB repositories
├─ scheduler/                         # TaskRetryScheduler, DailyReconciliationScheduler
├─ deadletter/                        # DeadLetterService
└─ task/
    ├─ TaskOrchestrator               # event → tasks
    ├─ TaskDispatcher                 # 派發到 ThreadPool
    ├─ TaskRunner                     # 執行 + lock + 紀錄
    ├─ TaskExecutor                   # interface
    ├─ TaskExecutorRegistry           # 自動掃描
    ├─ TaskService                    # 公開 API 用
    └─ executors/                     # 各 task type 實作
```

## 2. 加一個新事件類型

例如要加 `payment.refunded`：

1. `EventType` enum 新增。
2. `RabbitMqConfig`：新增 queue + binding，並在 `application.yml` 補 `app.rabbit.queues.payment-refunded`。
3. `OrderEventConsumer`：加 `@RabbitListener` 方法。
4. `TaskOrchestrator.handleEvent`：加 switch case → 建任務。
5. 若需要新任務類型 → 新增 `TaskType` enum + 對應 executor。

## 3. 加一個新任務類型

1. `TaskType` enum 加 case。
2. 建立 class 實作 `TaskExecutor`，`supports()` 回傳 enum name。
3. 加 `@Component`，啟動時 `TaskExecutorRegistry` 會自動註冊。
4. 在 `TaskOrchestrator.handleEvent` 視情況觸發。
5. 寫一個對應 unit test。

## 4. 加一個新 API endpoint

1. controller method + Swagger `@Operation`。
2. 用 `ApiResponse.ok(...)` 包裝回應。
3. 業務錯誤 throw `BusinessException(ErrorCode.X, "...")`，不要直接 return error JSON。
4. 寫測試（mock service 層）。

## 5. 跑測試

```powershell
# 全部
mvn -Dspring.profiles.active=test test

# 單一檔
mvn "-Dtest=IdempotencyServiceTest" test

# 看 surefire 報告
ls target/surefire-reports
```

## 6. 開發循環

```
改完程式
  ↓
mvn -DskipTests compile      # 看 compile 錯誤
  ↓
mvn test                     # unit test
  ↓
mvn spring-boot:run          # 本機跑
  ↓
.\scripts\smoke-test.ps1     # API 通透
  ↓
git commit / push
  ↓
GitHub Actions 自動跑 CI
```

## 7. 設定參數一次看懂

| 路徑 | 預設 | 用途 |
| --- | --- | --- |
| `app.task.retry.max-attempts` | 3 | 任務最多 attempt 次數 |
| `app.task.retry.initial-interval-ms` | 2000 | 第 1 次 retry backoff |
| `app.task.retry.multiplier` | 2.0 | 之後 backoff 倍數 |
| `app.task.pool.core-size` | 4 | ThreadPool 起始 thread |
| `app.task.pool.max-size` | 16 | 最大 thread |
| `app.task.pool.queue-capacity` | 200 | 排隊容量 |
| `app.idempotency.ttl-seconds` | 86400 | Redis idempotency key TTL |
| `app.lock.task-ttl-seconds` | 30 | task lock TTL |
| `app.notification.failure-rate` | 0.0 | 模擬失敗率 |
| `app.scheduler.retry-fixed-delay-ms` | 5000 | retry scheduler 掃描間隔 |
| `app.scheduler.daily-reconciliation-cron` | `0 30 2 * * *` | 對帳排程 (UTC) |

## 8. 代碼風格規約

- 任何 service 公開 method：必須有 Javadoc / 至少一行說明。
- 所有 public DTO：用 Lombok `@Data` + `@Builder`。
- 所有 enum：放 `common.enums`，用 PascalCase。
- 例外處理：業務錯走 `BusinessException`；資源不存在走 `ResourceNotFoundException`。

## 9. 常用快速指令

```powershell
# 重置全部資料
Invoke-RestMethod "http://localhost:8081/api/demo/reset" -Method POST

# 一鍵發 6 種事件
Invoke-RestMethod "http://localhost:8081/api/demo/publish-sample-events" -Method POST

# 看 monitoring
Invoke-RestMethod "http://localhost:8081/api/monitoring/summary"

# 跑對帳
Invoke-RestMethod "http://localhost:8081/api/reconciliation/run" -Method POST
```
