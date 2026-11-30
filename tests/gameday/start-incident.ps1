[CmdletBinding()]
param(
    [string]$IncidentId = "INC-LAB-001",

    [ValidateRange(30, 300)]
    [int]$MaxDurationSeconds = 180,

    [ValidateRange(1, 10)]
    [int]$Rate = 5,

    [ValidateSet("auto", "dependency-latency", "dependency-errors", "inventory-outage")]
    [string]$Scenario = "auto"
)

$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Net.Http

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$stateFile = Join-Path $scriptDir ".incident-state.json"
$pidFile = Join-Path $scriptDir ".incident.pid"

$PID | Out-File -FilePath $pidFile -Encoding ascii -Force

$selected = $Scenario
if ($selected -eq "auto") {
    $pool = @("dependency-latency", "dependency-errors", "inventory-outage")
    $selected = Get-Random -InputObject $pool
}

$startTime = Get-Date
$state = @{
    incidentId         = $IncidentId
    selectedScenario   = $selected
    startTime          = $startTime.ToString("yyyy-MM-ddTHH:mm:ssK")
    maxDurationSeconds = $MaxDurationSeconds
    rate               = $Rate
    status             = "active"
}
$state | ConvertTo-Json | Out-File -FilePath $stateFile -Encoding utf8 -Force

Write-Host "=============================================="
Write-Host "Identificador do incidente: $IncidentId"
Write-Host "Inicio: $($startTime.ToString('yyyy-MM-ddTHH:mm:ssK'))"
Write-Host "Duracao maxima: ${MaxDurationSeconds}s (recuperacao automatica habilitada)"
Write-Host "Comando de interrupcao emergencial: .\tests\gameday\stop-incident.ps1"
Write-Host "=============================================="
Write-Host "Carga moderada (${Rate} req/s) iniciada. Investigue via Grafana, Prometheus, Loki e Tempo."

$httpClient = [System.Net.Http.HttpClient]::new()
$httpClient.Timeout = [TimeSpan]::FromSeconds(6)
$intervalMs = [int](1000 / $Rate)
$deadline = $startTime.AddSeconds($MaxDurationSeconds)
$outageTriggered = $false

try {
    while ((Get-Date) -lt $deadline) {
        if ($selected -eq "inventory-outage" -and -not $outageTriggered) {
            docker compose stop inventory-api 2>&1 | Out-Null
            $outageTriggered = $true
        }

        $roll = Get-Random -Minimum 1 -Maximum 101
        $path = "/pedidos/1001/disponibilidade?cenario=normal"

        if ($selected -eq "dependency-latency" -and $roll -le 60) {
            $path = "/pedidos/1001/disponibilidade?cenario=lento"
        } elseif ($selected -eq "dependency-errors" -and $roll -le 45) {
            $path = "/pedidos/1001/disponibilidade?cenario=erro"
        } elseif ($roll -gt 70) {
            $path = "/pedidos/1001"
        }

        try {
            $resp = $httpClient.GetAsync("http://127.0.0.1:8080$path").GetAwaiter().GetResult()
            $resp.Dispose()
        } catch {
            # Erros de transporte sao tratados silenciosamente para manter a carga
        }

        Start-Sleep -Milliseconds $intervalMs
    }
} finally {
    $httpClient.Dispose()
    if ($outageTriggered) {
        docker compose start inventory-api 2>&1 | Out-Null
    }
    $endTime = Get-Date
    $state["endTime"] = $endTime.ToString("yyyy-MM-ddTHH:mm:ssK")
    $state["status"] = "ended"
    $state | ConvertTo-Json | Out-File -FilePath $stateFile -Encoding utf8 -Force
    Remove-Item -Path $pidFile -ErrorAction SilentlyContinue
    Write-Host "`nExercicio encerrado em $($endTime.ToString('yyyy-MM-ddTHH:mm:ssK')). Estado normal restaurado."
}
