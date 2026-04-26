# Troubleshooting / 常見錯誤

## 啟動時

### `Communications link failure (MySQL)`
- `docker compose ps` 確認 MySQL 是否 healthy。
- 改 `.env` 中 `MYSQL_PORT` 避開本機既有的 3306。
- `docker compose logs mysql` 看詳細錯誤。

### `Connection refused: localhost:6379`
- `docker exec dotp-redis redis-cli ping` 應回 `PONG`。
- 若沒有 Docker：在本機裝 redis 或 Memurai (Windows)，並修改 `.env`。

### `org.springframework.amqp.AmqpConnectException`
- 確認 RabbitMQ 已啟動：<http://localhost:15672> 能登入 (guest/guest)。
- 若改過 `RABBITMQ_PASSWORD`，記得 docker volume 內的舊資料還會記原密碼，可 `docker compose down -v` 重置。

### `Bean of type ... not found`
- 確認 `@SpringBootApplication` 在 `com.xu.taskplatform`，所有元件都在子套件下。
- IDE 跑時請選 `dev` profile。

## 執行階段

### 任務一直停在 PENDING
1. `docker compose logs app | findstr task-worker-` 看是否有執行紀錄。
2. ThreadPool 是否被佔滿？檢查 application log。
3. 該 task 的 lock 是否未釋放？`redis-cli KEYS lock:task:*` 看 ttl。

### 一直收到 DUPLICATED
- 若是測試發同一個 `eventId`，這是正常 idempotency 行為。
- 想清掉：`POST /api/demo/reset` 或 `redis-cli FLUSHDB`。

### DLQ 一直堆積
- 確認 executor 是否真的會成功（試 `failureRate=0` 後再發）。
- 看 `dead_letter_messages.failure_reason` 找根因。
- 處理：`POST /api/dead-letters/{dlId}/reprocess`。

### Swagger 連不上
- URL 是 `/swagger-ui/index.html`，不是 `/swagger-ui.html`。
- 檢查啟動 log 是否有 `Mapped "{[/v3/api-docs ...`。

### `port 8081 already in use`
```powershell
Get-NetTCPConnection -LocalPort 8081 | Select-Object OwningProcess
```
找到 PID 後 kill：
```powershell
Stop-Process -Id <PID> -Force
```
或改 `.env` 中 `SERVER_PORT=8082`。

## CI / CD

### GitHub Actions test 失敗
- 先在本機 `mvn -Dspring.profiles.active=test test`，確保通過。
- 若是 embedded mongo 啟動失敗，可能是 OS 不支援 - 把對應測試加 `@Disabled` 並開 issue。

### `Permission denied: scripts/*.ps1`
PowerShell 有 ExecutionPolicy 限制：
```powershell
Set-ExecutionPolicy -Scope CurrentUser -ExecutionPolicy RemoteSigned
```

## Git / GitHub

### `fatal: remote origin already exists`
```powershell
git remote set-url origin https://github.com/xu323/distributed-order-task-platform.git
```

### `Authentication failed`
- 改用 [Personal Access Token](https://github.com/settings/tokens)。
- Windows Credential Manager 會記下。第一次 push 時會跳出輸入。

### `Updates were rejected because the remote contains work`
```powershell
git pull --rebase origin main
git push
```

## 進階 debug 技巧

- 啟動加 `-Dlogging.level.com.xu.taskplatform=DEBUG`。
- RabbitMQ 內部訊息可在 management UI → Queues → `Get messages` 查看。
- Mongo 直連：`docker exec -it dotp-mongo mongosh task_platform_logs`。
- Redis 直連：`docker exec -it dotp-redis redis-cli`，常用：
  - `KEYS idem:event:*`
  - `KEYS lock:task:*`
  - `TTL <key>`
