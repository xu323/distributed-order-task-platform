# =====================================================================
# init-dev.ps1
# 用途：初始化本機開發環境 (PowerShell on Windows 11)
#  - 確認必要工具
#  - 複製 .env.example -> .env (若不存在)
#  - 啟動 docker-compose 的基礎服務
# =====================================================================

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot

Write-Host ""
Write-Host "===================================================" -ForegroundColor Cyan
Write-Host " distributed-order-task-platform - init-dev.ps1     " -ForegroundColor Cyan
Write-Host "===================================================" -ForegroundColor Cyan

function Require-Cmd($name) {
    if (-not (Get-Command $name -ErrorAction SilentlyContinue)) {
        Write-Warning "找不到指令: $name (請先安裝再繼續)"
        return $false
    }
    return $true
}

$ok = $true
$ok = (Require-Cmd "java")     -and $ok
$ok = (Require-Cmd "mvn")      -and $ok
$dockerOk = Require-Cmd "docker"

if (-not $ok) {
    Write-Host ""
    Write-Warning "請安裝 Java 21 與 Maven 後再執行此 script。"
    Write-Host "  - Java 21:  https://adoptium.net/zh-tw/temurin/releases/?version=21"
    Write-Host "  - Maven:    https://maven.apache.org/download.cgi"
    exit 1
}

# .env
$envFile = Join-Path $root ".env"
$exampleFile = Join-Path $root ".env.example"
if (-not (Test-Path $envFile)) {
    Write-Host "建立 .env (從 .env.example 複製)..." -ForegroundColor Green
    Copy-Item $exampleFile $envFile
} else {
    Write-Host ".env 已存在，跳過。" -ForegroundColor Yellow
}

if ($dockerOk) {
    Write-Host ""
    Write-Host "啟動基礎服務 (mysql / mongo / redis / rabbitmq)..." -ForegroundColor Green
    docker compose -f (Join-Path $root "docker-compose.yml") up -d mysql mongodb redis rabbitmq
    Write-Host "等待服務啟動 (約 30 秒)..." -ForegroundColor Cyan
    Start-Sleep -Seconds 30
    docker compose ps
} else {
    Write-Warning "未偵測到 docker，跳過容器啟動。請改用本機安裝的 MySQL / Mongo / Redis / RabbitMQ。"
}

Write-Host ""
Write-Host "完成。下一步：" -ForegroundColor Green
Write-Host "  mvn -DskipTests spring-boot:run"
Write-Host "  瀏覽 http://localhost:8081/swagger-ui/index.html"
