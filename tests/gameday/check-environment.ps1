[CmdletBinding()]
param()

$ErrorActionPreference = "Stop"

Write-Host "=== Game Day: Verificacao do Ambiente ==="

$psOut = docker compose ps --format json 2>&1
if ($LASTEXITCODE -ne 0) {
    throw "Falha ao consultar docker compose ps: $psOut"
}

$containers = $psOut | ForEach-Object { $_ | ConvertFrom-Json }
foreach ($c in $containers) {
    Write-Host ("  Container {0,-18} State={1,-10} Health={2}" -f $c.Service, $c.State, $c.Health)
}

$targets = Invoke-RestMethod -Uri "http://127.0.0.1:9090/api/v1/targets" -TimeoutSec 10
$downTargets = @($targets.data.activeTargets | Where-Object { $_.health -ne "up" })
Write-Host ("Prometheus targets ativos: {0} | Down: {1}" -f $targets.data.activeTargets.Count, $downTargets.Count)

$amAlerts = Invoke-RestMethod -Uri "http://127.0.0.1:9093/api/v2/alerts" -TimeoutSec 10
Write-Host ("Alertmanager alertas ativos: {0}" -f $amAlerts.Count)

$pair = "admin:lab-admin-change-me"
$b64 = [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes($pair))
$headers = @{ Authorization = "Basic $b64" }

foreach ($uid in @("orders-api-overview", "orders-api-logs", "orders-api-reliability")) {
    $d = Invoke-RestMethod -Uri "http://127.0.0.1:3000/api/dashboards/uid/$uid" -Headers $headers -TimeoutSec 10
    Write-Host ("Dashboard OK: {0} (uid={1})" -f $d.dashboard.title, $uid)
}

Write-Host "Ambiente pronto para o Game Day."
