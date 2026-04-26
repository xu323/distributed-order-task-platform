# =====================================================================
# smoke-test.ps1
# 用途：對啟動中的應用程式做 smoke test，呼叫 health / monitoring API
# 預設目標：http://localhost:8081
# =====================================================================

param(
    [string]$BaseUrl = "http://localhost:8081"
)

$ErrorActionPreference = "Stop"
Write-Host ""
Write-Host "Smoke test against $BaseUrl" -ForegroundColor Cyan

function Hit($path) {
    Write-Host ""
    Write-Host "GET $path" -ForegroundColor Yellow
    try {
        $resp = Invoke-RestMethod -Uri "$BaseUrl$path" -Method GET -TimeoutSec 10
        $resp | ConvertTo-Json -Depth 6
    } catch {
        Write-Warning "Failed: $($_.Exception.Message)"
        exit 1
    }
}

function Post($path) {
    Write-Host ""
    Write-Host "POST $path" -ForegroundColor Yellow
    try {
        $resp = Invoke-RestMethod -Uri "$BaseUrl$path" -Method POST -TimeoutSec 10
        $resp | ConvertTo-Json -Depth 6
    } catch {
        Write-Warning "Failed: $($_.Exception.Message)"
        exit 1
    }
}

Hit "/health"
Hit "/api/monitoring/summary"
Hit "/api/monitoring/throughput"
Post "/api/demo/publish-sample-events"

Write-Host ""
Write-Host "Smoke test PASSED ✓" -ForegroundColor Green
