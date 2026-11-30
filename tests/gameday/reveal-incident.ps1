[CmdletBinding()]
param()

$ErrorActionPreference = "Stop"

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$stateFile = Join-Path $scriptDir ".incident-state.json"

if (-not (Test-Path $stateFile)) {
    Write-Host "Nenhum incidente registrado em $stateFile."
    exit 0
}

$state = Get-Content $stateFile -Raw | ConvertFrom-Json
Write-Host "=== Revelacao do Game Day ==="
Write-Host "Incidente:          $($state.incidentId)"
Write-Host "Cenario injetado:   $($state.selectedScenario)"
Write-Host "Inicio:             $($state.startTime)"
Write-Host "Status:             $($state.status)"
if ($state.endTime) { Write-Host "Termino:            $($state.endTime)" }
if ($state.stoppedAt) { Write-Host "Parada manual:      $($state.stoppedAt)" }
