# 安全 / Code Quality 筆記

## 已落實

| 項目 | 做法 |
| --- | --- |
| SQL Injection | 全部使用 JPA / Spring Data 的 `?:`/JPQL 參數化，沒有手寫 string concat |
| 密碼 / Secret | `.env.example` 提供範例；`.env`、`application-local.yml` 在 `.gitignore` |
| 全域例外 | `GlobalExceptionHandler` 統一格式 |
| 輸入驗證 | Bean Validation：`@Valid`, `@NotNull`, `@DecimalMin/Max` |
| 錯誤碼 | `ErrorCode` enum，避免硬編字串 |
| API 統一回應 | `ApiResponse<T>` 強制所有 controller 走相同格式 |
| 任務並發 | Redis lock + JPA `@Version` 樂觀鎖 |
| 訊息 manual ack | 處理完成才 ack，避免訊息遺失 |

## 注意事項 / 待補

- 目前 `/api/demo/*` 沒有任何權限保護，正式環境必須加 Spring Security 或 IP allow list。
- `/api/notifications/simulate-failure` 同上。
- 沒有 rate limit。建議上線時放在 Nginx / API gateway 後。
- 沒有 audit log。可在 `GlobalExceptionHandler` 與重要 service 加 audit。
- 預設沒開啟 HTTPS。Production 應由 reverse proxy 處理。

## Bean Validation 範例

```java
public class SimulateNotificationFailureRequest {
    @DecimalMin("0.0") @DecimalMax("1.0")
    private double failureRate;
}
```

請求格式錯誤時會由 `GlobalExceptionHandler.handleValidation` 回傳 400：

```json
{
  "success": false,
  "code": "VALIDATION_FAILED",
  "data": { "failureRate": "must be greater than or equal to 0.0" }
}
```

## 程式碼風格

- Lombok：`@Data`, `@Builder`, `@RequiredArgsConstructor`，避免 boilerplate。
- Slf4j：用 `@Slf4j` + `log.info("...{}...{}", a, b)`，不要 string concat。
- 無檢查例外的業務錯誤：丟 `BusinessException(ErrorCode.X, "msg")`，由全域 handler 接管。
- DTO ↔ Entity：用 MapStruct 編譯期生成。
- Test：必加 `@DisplayName` 中文化，`@ExtendWith(MockitoExtension.class)`。

## Optional Linter

可以加：

- `mvn-spotless-plugin` + Google Java Format
- `mvn-checkstyle-plugin` + 預設規則

但對初學者來說會卡住流程，本專案先不啟用。

## Commit 風格建議

- `feat: 新增 X 功能`
- `fix: 修正 Y 問題`
- `chore: 升級依賴`
- `docs: 補 README`
- `test: 加單元測試`
