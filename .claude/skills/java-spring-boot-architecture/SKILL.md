---
name: java-spring-boot-architecture
description: 在本專案進行 Spring Boot 後端設計、加入新模組或重構時使用。確保保持 controller→service→repository 分層與 ApiResponse 統一格式。
---

# Spring Boot 架構技能

## 何時使用
- 新增 controller、service、repository 三層中的任一層。
- 加入新的事件、任務或排程器。
- 引入新依賴（Maven）。

## 工作步驟
1. **先讀**：`docs/architecture.md`, `docs/project-guide.md` 弄清楚分層責任。
2. **位置**：把新類別放到對應 package（`controller/`, `service/`, `repository/`...），不要堆積在 root package。
3. **回應**：所有 REST API 回 `ApiResponse<T>`，錯誤丟 `BusinessException(ErrorCode.X, "...")`。
4. **Validation**：DTO 加 Bean Validation 註解（`@NotNull`, `@DecimalMin/Max`），controller method 加 `@Valid`。
5. **Test**：每個 public service method 至少一個 unit test，命名為 `<ClassName>Test`，使用 `@DisplayName` 中文說明。
6. **Doc**：若新增公開行為，更新對應 `docs/*.md` 與 README。

## 品質標準
- 不要把業務邏輯寫在 controller。
- 不要在 entity 寫商業邏輯。
- 不要直接 throw `RuntimeException`，要使用 `BusinessException` + `ErrorCode`。
- Logging：`@Slf4j` + 占位符 `{}`，不要字串相加。

## 禁止事項
- 不要硬編 password/token，用 `application.yml` + 環境變數。
- 不要用 `System.out.println`。
- 不要繞過 `GlobalExceptionHandler` 自己手寫 `ResponseEntity` error。

## 輸出格式
- 每個檔案完整輸出，不要 diff。
- 一個 PR 內檔案不超過 8 個（過多請拆 PR）。
