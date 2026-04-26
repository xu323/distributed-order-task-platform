---
name: mysql-mongodb-data-design
description: 設計或變更 MySQL schema / Mongo collection、Flyway migration、索引時使用。
---

# 資料層設計技能

## 何時使用
- 加 MySQL 表、欄位、索引。
- 加 MongoDB collection / index。
- 寫新 Flyway migration。

## 工作步驟
1. **MySQL**：
   - 加新 entity 在 `entity/`，加對應 repository。
   - 在 `src/main/resources/db/migration/V<n>__<desc>.sql` 寫 migration，**不修改已 applied migration**。
   - 建索引：高頻查詢欄位 + `(status, time)` 組合索引。
2. **MongoDB**：
   - 加 `@Document` class，`@Indexed` 標欄位。
   - `auto-index-creation: true` 啟用，可用 unit test 確認 index 建好。
3. **欄位選型**：
   - 字串長度建議：id/uuid 64、敘述 200/500/1000、payload 用 `TEXT`。
   - DateTime 用 `Instant` + `DATETIME(6)`。
4. **測試**：H2 profile 測 schema migration 與 repository 行為。

## 品質標準
- 任何 unique 欄位都要 explicit 命名 `uk_<table>_<col>`。
- 任何索引都要 explicit 命名 `ix_<table>_<col>`。
- Migration SQL 大寫 keyword，欄位下劃線。

## 禁止事項
- 不要對已上線 migration 編輯。
- 不要在 entity 直接定義 `@OneToMany`（避免 N+1）；用 explicit query。
- 不要在 Mongo 拿來做 transaction-critical 的儲存（用 MySQL）。

## 輸出格式
- 完整提供新 entity / migration / repository。
