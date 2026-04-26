# =====================================================================
# publish-sample-events.ps1
# 用途：模擬 high-throughput-order-service 發送訂單事件到本服務
# 預設透過本服務的 /api/events/simulate 進入 RabbitMQ
# =====================================================================

param(
    [string]$BaseUrl = "http://localhost:8081",
    [int]$Count = 5
)

$ErrorActionPreference = "Stop"

function PostEvent($body) {
    $json = $body | ConvertTo-Json -Depth 6
    Invoke-RestMethod -Uri "$BaseUrl/api/events/simulate" -Method POST -Body $json -ContentType "application/json"
}

Write-Host ""
Write-Host "Publishing $Count sample events to $BaseUrl ..." -ForegroundColor Cyan

for ($i = 1; $i -le $Count; $i++) {
    $orderId = "demo-order-{0:D6}" -f (Get-Random -Minimum 1 -Maximum 999999)
    $userId  = "demo-user-{0:D4}"  -f (Get-Random -Minimum 1 -Maximum 9999)

    foreach ($type in @("ORDER_CREATED", "INVENTORY_DEDUCTED", "ORDER_PAID")) {
        $body = @{
            eventType = $type
            orderId   = $orderId
            userId    = $userId
            amount    = 199.99
            quantity  = 1
            productId = "SKU-DEMO-001"
        }
        try {
            $r = PostEvent $body
            Write-Host "  [$i] $type orderId=$orderId eventId=$($r.data.eventId)" -ForegroundColor Green
        } catch {
            Write-Warning "  Failed to publish $type for orderId=$orderId : $($_.Exception.Message)"
        }
    }
}

Write-Host ""
Write-Host "完成。可至 http://localhost:15672 查看 RabbitMQ；至 http://localhost:8081/swagger-ui/index.html 試打 monitoring API" -ForegroundColor Cyan
