---
name: distributed-task-engine
description: 修改任務狀態機、新增 task type、調整 retry / DLQ 規則時使用。確保任務生命週期保持一致。
---

# 分散式任務引擎技能

## 何時使用
- 新增 `TaskType`。
- 改變狀態流轉規則。
- 修改 retry policy / Dead Letter 行為。
- 增/刪 `TaskExecutor`。

## 工作步驟
1. **Enum**：先改 `common.enums.TaskType`。
2. **Executor**：建立 `xxxExecutor implements TaskExecutor`，`@Component`，`supports()` 回傳 enum name。
3. **Idempotent**：executor 必須是 idempotent（多執行幾次結果相同）。
4. **Test**：寫 unit test 驗 executor 的成功與失敗路徑。
5. **Orchestrator**：若這個 task 由事件觸發，更新 `TaskOrchestrator.handleEvent` 的 switch。
6. **Doc**：更新 `docs/task-engine-design.md` 中的表格。

## 品質標準
- 使用 `TaskRunner`，不要自行寫 retry 流程。
- 失敗就 throw exception；TaskRunner 會處理 retry / DEAD_LETTER。
- Executor 不直接寫 `task_jobs` 狀態（讓 TaskRunner 集中管理）。

## 禁止事項
- 不要在 executor 內 catch 所有 exception 並吞掉 → 會讓 retry 失效。
- 不要在 executor 內呼叫 `Thread.sleep` 拖長執行時間 → 改用 backoff 機制。
- 不要新增 task type 卻沒寫 executor，會在啟動時的 `TaskExecutorRegistry` 報錯。

## 輸出格式
- 完整提供新檔案 + 更新後的 enum + orchestrator switch。
