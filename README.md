# distributed-order-task-platform

> 分散式訂單事件與任務處理平台 — 配合 [`high-throughput-order-service`](https://github.com/xu323/high-throughput-order-service) 使用，負責消費訂單事件、產生與重試任務、防重複、死信處理、通知、對帳與監控。

[![Java](https://img.shields.io/badge/Java-21-orange)](https://adoptium.net)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.5-brightgreen)](https://spring.io/projects/spring-boot)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

---

## 1. 專案介紹

`distributed-order-task-platform` 是一個 Spring Boot 後端系統，目標是把上游的訂單事件（來自 `high-throughput-order-service` 的 RabbitMQ 訊息）轉換為可靠、可觀測、可重試、可對帳的內部任務流程。

它解決以下分散式系統常見痛點：

- **事件重複**：使用 Redis SETNX + MySQL unique index 雙層 idempotency。
- **任務失敗**：自動 backoff 重試、超出次數後送進 dead letter。
- **同一任務被多個 worker 同時執行**：使用 Redis 分散式鎖。
- **死信處理**：保留所有失敗訊息並提供 API 重新處理。
- **資料一致性**：每日對帳，比對上游與本系統紀錄。
- **可觀測性**：統一的 monitoring summary API。

## 2. 系統架構圖

```
┌──────────────────────────────┐         ┌──────────────────────────────┐
│ high-throughput-order-service│  events │ distributed-order-task-      │
│  (port 8080)                 │ ──────► │ platform (port 8081)         │
│  下單 / 扣庫存 / 付款 / 取消  │ RabbitMQ│  事件 ingest / 任務派發       │
└──────────────────────────────┘         │  /retry / DLQ / 通知 / 對帳   │
                                         └──────────────────────────────┘
                                                    │
       ┌──────────────┬───────────────┬─────────────┼────────────┐
       ▼              ▼               ▼             ▼            ▼
   MySQL          MongoDB          Redis        RabbitMQ      ThreadPool
  (狀態表)       (raw log)      (idem/lock)    (event bus)    (背景任務)
```

完整架構描述請見 [docs/architecture.md](docs/architecture.md)。

## 3. 技術棧

| 類別 | 技術 |
| --- | --- |
| 語言 / Runtime | Java 21 (Temurin) |
| 框架 | Spring Boot 3.3.5 |
| 建置 | Maven |
| 資料層 | MySQL 8 (Flyway), MongoDB 7, Redis 7 |
| 訊息 | RabbitMQ 3.13 (Topic + DLX + Retry) |
| 文件 | springdoc-openapi (Swagger UI) |
| 對映 | MapStruct |
| 工具 | Lombok |
| 容器 | Docker + Docker Compose |
| CI | GitHub Actions |
| 測試 | JUnit 5 + Mockito + AssertJ + H2 + Embedded Mongo |

## 4. 與 high-throughput-order-service 的整合

| 角色 | 服務 | 預設 port |
| --- | --- | --- |
| 訂單寫入 / 扣庫存 / 付款 / 取消 | high-throughput-order-service | 8080 |
| 事件消費 / 任務 / 通知 / 對帳 / 監控 | **distributed-order-task-platform** | **8081** |

兩個服務透過共用的 RabbitMQ exchange `order.events.exchange` 交換以下事件：

```
order.created   /  order.paid       / order.cancelled / order.expired
inventory.deducted / inventory.released
```

每個事件需要帶 `eventId` (UUID) 作為 idempotency key。

## 5. 核心流程

```
RabbitMQ message
   │
   ▼
EventIngestService
   ├── Redis SETNX 去重 (idem:event:<eventId>)
   ├── MySQL event_inbox 寫入 + unique index 第二層保護
   ├── MongoDB raw_event_logs 保留原始 payload
   └── TaskOrchestrator → 建立 TaskJob (PENDING)
        │
        ▼
TaskDispatcher → ThreadPool
        │
        ▼
TaskRunner
   ├── 取 Redis 分散式鎖 (lock:task:<taskId>, TTL)
   ├── TaskExecutor.execute()
   │     ├── 成功 → SUCCESS + task_attempts + execution_log
   │     └── 失敗 → 重試 (exp backoff) 或 DEAD_LETTER
   └── 釋放鎖
```

## 6. API 範例

完整 API 文件請開啟 Swagger UI：`http://localhost:8081/swagger-ui/index.html`，亦可參考 [docs/api.md](docs/api.md)。

```bash
# 健康檢查
curl http://localhost:8081/health

# 模擬訂單事件
curl -X POST http://localhost:8081/api/events/simulate \
  -H "Content-Type: application/json" \
  -d '{"eventType":"ORDER_CREATED","orderId":"o-1","userId":"u-1","amount":199.99}'

# 監控統計
curl http://localhost:8081/api/monitoring/summary

# 查任務
curl http://localhost:8081/api/tasks?status=SUCCESS

# 重新處理某筆死信
curl -X POST http://localhost:8081/api/dead-letters/<dlId>/reprocess
```

## 7. 快速啟動 (Windows 11 + PowerShell)

```powershell
# 1) 複製環境檔
Copy-Item .env.example .env

# 2) 啟動基礎服務 (MySQL / MongoDB / Redis / RabbitMQ)
docker compose up -d mysql mongodb redis rabbitmq

# 3) 啟動 Spring Boot
mvn spring-boot:run "-Dspring-boot.run.profiles=dev"

# 4) 開啟 Swagger
Start-Process "http://localhost:8081/swagger-ui/index.html"
```

詳細手把手教學請見 [使用方法.md](使用方法.md)。

## 8. 測試

```powershell
mvn -Dspring.profiles.active=test test
```

## 9. CI / CD

GitHub Actions workflow 位於 [.github/workflows/ci.yml](.github/workflows/ci.yml)：

| 觸發 | 執行內容 |
| --- | --- |
| `pull_request` → main | 編譯 → unit tests → Docker build check (不 push) → docs check |
| `push` 到 main | 編譯 → unit tests → **publish image 到 GHCR** (`latest` + `sha-<short>`) |
| `push tag v*.*.*` | 編譯 → unit tests → publish image (`v0.1.0` + `0.1` + `latest`) |

### 使用發佈到 GHCR 的 image

```powershell
# 拉最新 main image
docker pull ghcr.io/xu323/distributed-order-task-platform:latest

# 拉特定版本
docker pull ghcr.io/xu323/distributed-order-task-platform:0.1.0
```

> 第一次 publish 後，image 預設是 **private**。請至 GitHub repo
> → `Packages` → 進入 package → `Package settings` →
> `Change visibility` 改為 public，或邀請其他帳號 collaborator
> 才能讓非作者拉 image。

要把目前 `docker-compose.yml` 中本機 build 的 app 換成 GHCR image，
把 `app` service 的 `build: .` 改成 `image: ghcr.io/xu323/distributed-order-task-platform:latest` 即可。

### 發佈正式版本

```powershell
git tag v0.1.0
git push --tags
```

CI 會自動 build + push `0.1.0` / `0.1` / `latest` 三個 tag。

## 10. 技術設計重點

| 主題 | 文件 |
| --- | --- |
| 整體架構 | [docs/architecture.md](docs/architecture.md) |
| 研究筆記 (為何選用這些設計) | [docs/research-notes.md](docs/research-notes.md) |
| API spec | [docs/api.md](docs/api.md) |
| RabbitMQ 設計 | [docs/messaging-design.md](docs/messaging-design.md) |
| 任務引擎 | [docs/task-engine-design.md](docs/task-engine-design.md) |
| Idempotency | [docs/idempotency-design.md](docs/idempotency-design.md) |
| 資料庫設計 | [docs/database-design.md](docs/database-design.md) |
| 通知 mock | [docs/notification-design.md](docs/notification-design.md) |
| 對帳 | [docs/reconciliation-design.md](docs/reconciliation-design.md) |
| 監控 | [docs/monitoring-design.md](docs/monitoring-design.md) |
| 安全 | [docs/security-notes.md](docs/security-notes.md) |
| 入門指南 | [docs/project-guide.md](docs/project-guide.md) |
| 疑難排解 | [docs/troubleshooting.md](docs/troubleshooting.md) |

## 11. 未來擴充

- 把 mock 通知換成真的 Email/SMS/Webhook 整合 (SendGrid / Twilio / 自家 webhook)。
- 對帳改成從 high-throughput-order-service 的 HTTP API 拉取摘要 (目前是模擬)。
- 加 OAuth2 / Spring Security，把 `/api/demo/*` 限制在 admin。
- 接 Prometheus + Grafana，並把 system_metrics 改為 push gateway。
- Outbox pattern：把出貨任務改為先寫 outbox table，再由排程推送下游。

## 12. License

MIT
