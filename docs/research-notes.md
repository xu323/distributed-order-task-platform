# 研究筆記

> 在動工前蒐集的關鍵設計取捨。讓未來修改的人能快速理解「為什麼這樣寫」。

## 1. 訊息系統為何要做 idempotency

RabbitMQ 預設 at-least-once，consumer crash + redeliver、producer retry 都會造成同一邏輯事件重複送達。如果消費端對「事件處理」與「狀態更新」沒有去重，會導致：

- 通知被寄兩次
- 庫存被扣兩次
- 對帳數字爆炸

業界常見做法：

1. **Outbox/Inbox pattern**：DB 端唯一鍵保證最多一次。
2. **Redis SETNX**：低延遲檢查，TTL = 重複窗口。
3. **訊息序號 + last-processed cursor**：適用順序事件流，較複雜。

本專案採 1 + 2 雙層：Redis 處理 99% 流量，DB unique index 是最後防線。

## 2. RabbitMQ retry / DLQ 設計選擇

業界常見三種：

| 方案 | 優點 | 缺點 |
| --- | --- | --- |
| (A) Spring Retry 內建（in-memory） | 設定簡單 | crash 後重試紀錄會遺失、阻塞 consumer |
| (B) DLX + TTL queue + 自動 requeue | 完全用 RabbitMQ 原語、零阻塞 | 設定多、要管 retry queue |
| (C) 業務表 `task_jobs` 自己 retry | 可觀測性最高、排程彈性最大 | 程式較多、要寫 scheduler |

本專案：**B + C 混合**

- B：訊息消費失敗 → DLX → DLQ，留底並可手動 reprocess。
- C：任務執行失敗 → `task_jobs.status = RETRYING` → `TaskRetryScheduler` 排程重跑，含 exponential backoff。

理由：訊息層只負責「事件不丟」，業務層的重試對工程師更直觀，每筆 attempt 都有 SQL 紀錄。

## 3. 為何 Redis lock 也要 TTL

Redis lock 用途：避免 retry scheduler 和手動 `POST /tasks/{id}/retry` 同時跑同一任務。

如果 worker process crash 後沒釋放 lock，要靠 TTL 兜底，否則該 task 永遠卡住。

設計：`tryLock` 帶 token (UUID)，釋放時用 Lua script 比對 token 才 DEL，避免錯誤刪除別人的鎖。

## 4. 為何 ThreadPool 用 CallerRunsPolicy

預設 AbortPolicy 在滿載時會 throw RejectedExecutionException，可能讓 RabbitMQ consumer 直接 nack 訊息進 DLQ，不是我們要的行為。

CallerRunsPolicy = 滿載時讓呼叫線程（多半是 RabbitMQ listener）自己跑，達到 back-pressure 效果，會自然減速 consume。

## 5. 為何選 MapStruct 而不是手寫 mapper

- 編譯期生成、零反射、效能高。
- 容易維護：欄位增減一目了然，不用手寫 getter/setter。
- 如果這個專案放生不維護，產出的 mapper class 是 plain Java，可直接看。

## 6. MySQL + MongoDB 混合的取捨

| 用途 | 選用 | 原因 |
| --- | --- | --- |
| 任務狀態、事件 inbox、對帳表 | MySQL | 需要 ACID、unique index、JOIN 查詢 |
| 原始 payload、執行 log、錯誤 | MongoDB | schema-less、寫入吞吐高、可保留半結構資料 |

對帳/監控的關鍵指標**只查 MySQL**，避免 Mongo 故障造成 dashboard 掛掉。

## 7. 為何不一次跑 Testcontainers 整合測試

Testcontainers 可以拉真實 MySQL/Mongo/Redis/Rabbit container，但：

- CI 啟動時間 +3~5 分鐘
- Windows 開發者不一定有 Docker Desktop
- 此專案重點是「設計與工程實踐」，整合測試的 ROI 在初期不高

折衷：
- Unit test 用 Mockito。
- 留 `TaskPlatformApplicationTests` 做 smoke context，預設 `@Disabled`，要驗時拿掉註解 + docker-compose 啟動服務。
- CI 只跑 unit test + Docker build check + docs check。

## 8. Java 17 vs 21

選 21：

- LTS（2026-04 已正式 GA 兩年，生態足夠成熟）
- pattern matching for switch、records、virtual threads（未來如果要把 ThreadPool 改 virtual thread executor 很方便）
- 與 sibling 專案 high-throughput-order-service 一致

## 9. Maven vs Gradle

選 Maven：

- 與 sibling 專案一致
- 設定固定、新手友善、IDE 支援度最佳
- spring-boot-starter-parent 提供版本對齊
