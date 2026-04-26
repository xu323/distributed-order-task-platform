---
name: java-unit-testing
description: 為 Spring Boot service / controller / consumer 撰寫單元測試或輕量整合測試時使用。
---

# Java 單元測試技能

## 何時使用
- 加新 service、controller、consumer 時補測。
- 修 bug 時補 regression test。

## 工作步驟
1. **檔名**：`<Production Class>Test`，放在 `src/test/java` 同 package 下。
2. **基本套裝**：
   - `@ExtendWith(MockitoExtension.class)`
   - `@DisplayName` 中文化每個 test class / method
   - 用 `@Mock` + 建構子注入避免 reflection 不一致。
3. **斷言**：用 AssertJ：`assertThat(...).isEqualTo(...)`、`assertThatThrownBy(...).isInstanceOf(...)`。
4. **資料庫測試**：
   - 預設使用 H2 (test profile)，不要連真實 MySQL。
   - Mongo 測試：用 embedded mongo（已加 `de.flapdoodle.embed.mongo.spring30x`）。
5. **MQ 測試**：盡量 mock。spring-rabbit-test 只在必要時使用。
6. **測試命名**：方法名以英文 camelCase 描述，但 `@DisplayName` 用繁體中文寫情境。

## 品質標準
- 每個 service 至少：成功路徑、失敗路徑、邊界值。
- 不要在 unit test 中跑 application context（除非真的需要）。
- 測試不能依賴系統時間順序，用 `Instant.now()` 注入或 mock。

## 禁止事項
- 不要 `Thread.sleep` 等待結果。
- 不要 catch + log + 不重 throw（會讓測試 false-positive）。
- 不要連線真實外部服務。

## 輸出格式
- 每加一個生產類別都要至少一個對應 test 檔。
