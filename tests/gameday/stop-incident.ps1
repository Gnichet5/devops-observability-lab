[CmdletBinding()]
param()

$ErrorActionPreference = "Stop"

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$pidFile = Join-Path $scriptDir ".incident.pid"
$stateFile = Join-Path $scriptDir ".incident-state.json"

Write-Host "=== Interrupcao Emergencial do Game Day ==="

if (Test-Path $pidFile) {
    $targetPid = (Get-Content $pidFile -Raw).Trim()
    if ($targetPid -match '^\d+$') {
        $proc = Get-Process -Id ([int]$targetPid) -ErrorAction SilentlyContinue
        if ($proc) {
            Stop-Process -Id $proc.Id -Force
            Write-Host "Processo de carga encerrado (PID=$targetPid)."
        }
    }
    Remove-Item -Path $pidFile -ErrorAction SilentlyContinue
}

Write-Host "Garantindo inventory-api em execucao..."
docker compose start inventory-api 2>&1 | Out-Null

for ($i = 0; $i -lt 15; $i++) {
    $h = docker inspect -f '{{.State.Health.Status}}' inventory-api 2>$null
    if ($h -eq "healthy") { break }
    Start-Sleep -Seconds 2
}

if (Test-Path $stateFile) {
    $state = Get-Content $stateFile -Raw | ConvertFrom-Json
    $state.status = "stopped_manually"
    $state | Add-Member -NotePropertyName "stoppedAt" -NotePropertyValue ((Get-Date).ToString("yyyy-MM-ddTHH:mm:ssK")) -Force
    $state | ConvertTo-Json | Out-File -FilePath $stateFile -Encoding utf8 -Force
}

Write-Host "Mitigacao concluida: servicos restaurados."
