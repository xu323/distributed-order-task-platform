---
name: cicd-quality
description: 維護 GitHub Actions workflow、Dockerfile、PowerShell scripts，或加新的 CI 階段時使用。
---

# CI/CD 與品質技能

## 何時使用
- 加新 GitHub Actions job / step。
- 修 Dockerfile（升級 base image / 多階段）。
- 改 PowerShell scripts。

## 工作步驟
1. **Workflow**：放 `.github/workflows/`，命名 `<purpose>.yml`。
2. **Cache**：Maven cache 必開（`actions/setup-java@v4` with `cache: maven`）。
3. **失敗 artifact**：surefire reports 一定要在 `if: failure()` 上傳。
4. **Docker**：
   - 多階段 build (`FROM maven:... AS build` → `FROM eclipse-temurin:21-jre`)。
   - 不複製 `.git`、`.idea` 等。可加 `.dockerignore`。
5. **Scripts**：
   - PowerShell：`$ErrorActionPreference = "Stop"`，避免錯誤被吞。
   - 不要硬編 port，改成參數。
6. **Docs check**：CI 必驗 README/使用方法.md/docs/* 全部存在。

## 品質標準
- workflow 加 `permissions: contents: read`，不要預設給 write。
- 不要 push image 到 docker hub；只在 CI 內 build 驗證。
- timeout-minutes 設在每個 job，避免卡死。

## 禁止事項
- 不要在 workflow 中暴露 secret（`echo $SECRET` 之類）。
- 不要 skip hooks (`--no-verify`)。
- 不要 pin 到 master/main，用 `@v4` major version。

## 輸出格式
- workflow 改動請附 diff 描述。
- 新 script 必須有開頭註解（用途 / 參數 / 範例）。
