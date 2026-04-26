---
name: redis-idempotency-lock
description: 修改事件去重 (SETNX)、分散式鎖、TTL、Lua 腳本相關邏輯時使用。
---

# Redis Idempotency / Lock 技能

## 何時使用
- 改 `IdempotencyService`、`RedisLockService`。
- 加新的 lock 對象。
- 調整 TTL。

## 工作步驟
1. **Idempotency**：永遠用 `setIfAbsent(key, value, ttl)` (即 SET NX EX)。
2. **TTL** 必須有界：`app.idempotency.ttl-seconds`。Lock TTL 從 `app.lock.task-ttl-seconds` 取。
3. **Token-based unlock**：`unlock` 用 Lua script 比對 token，避免誤刪。
4. **Key naming**：`idem:event:<eventId>`、`lock:<scope>:<id>`，命名統一以利掃描。
5. **Test**：mock `StringRedisTemplate`、`ValueOperations`，驗 `setIfAbsent` / `delete` 被以正確參數呼叫。

## 品質標準
- 不要寫 lock 而不設 TTL → 持鎖者掛掉會永遠鎖。
- 對失敗事件如何處理 idempotency key 要在 service 層明確（例如 `release()`）。

## 禁止事項
- 不要使用同步 java lock 取代 Redis lock 來「跨節點」協調。
- 不要把 token 寫死成固定字串。
- 不要在 lua script 中做副作用過多的邏輯（保持原子單純）。

## 輸出格式
- 修改 `unlock` lua 時，請在 PR 說明前後行為差異。
