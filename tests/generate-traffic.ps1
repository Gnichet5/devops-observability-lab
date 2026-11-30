<#
.SYNOPSIS
    Gerador de trafego local para o Lab 04 (orders-api).

.DESCRIPTION
    Envia requisicoes HTTP para os endpoints locais do laboratorio para exercitar
    metricas RED (Rate, Errors, Duration) no Prometheus sem depender de ferramentas externas.

.EXAMPLE
    .\tests\generate-traffic.ps1 -Scenario baseline -DurationSeconds 30
    .\tests\generate-traffic.ps1 -Scenario degradacao -DurationSeconds 30
    .\tests\generate-traffic.ps1 -Scenario recuperacao -DurationSeconds 30
#>
[CmdletBinding()]
param(
    [ValidateSet("baseline", "degradacao", "recuperacao", "custom")]
    [string]$Scenario = "baseline",

    [ValidateRange(1, 300)]
    [int]$DurationSeconds = 30,

    [ValidateRange(50, 10000)]
    [int]$IntervalMs = 250,

    [string]$BaseUrl = "http://127.0.0.1:8080",

    [ValidateRange(0, 100)]
    [int]$OkWeight = 90,

    [ValidateRange(0, 100)]
    [int]$NotFoundWeight = 10,

    [ValidateRange(0, 100)]
    [int]$ErrorWeight = 0,

    [ValidateRange(0, 100)]
    [int]$SlowWeight = 0
)

$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Net.Http

# Garante que apenas endpoints locais do laboratorio sejam utilizados
$uri = [System.Uri]$BaseUrl
if ($uri.Host -notin @("127.0.0.1", "localhost")) {
    throw "BaseUrl invalida: '$BaseUrl'. Este script aceita apenas localhost ou 127.0.0.1."
}

switch ($Scenario) {
    "baseline" {
        $OkWeight = 90
        $NotFoundWeight = 10
        $ErrorWeight = 0
        $SlowWeight = 0
    }
    "degradacao" {
        $OkWeight = 40
        $NotFoundWeight = 10
        $ErrorWeight = 25
        $SlowWeight = 25
    }
    "recuperacao" {
        $OkWeight = 92
        $NotFoundWeight = 8
        $ErrorWeight = 0
        $SlowWeight = 0
    }
}

$totalWeight = $OkWeight + $NotFoundWeight + $ErrorWeight + $SlowWeight
if ($totalWeight -le 0) {
    throw "A soma dos pesos de distribuicao deve ser maior que zero."
}

function Select-TargetPath {
    $roll = Get-Random -Minimum 1 -Maximum ($totalWeight + 1)
    if ($roll -le $OkWeight) {
        return "/pedidos/1001"
    }
    if ($roll -le ($OkWeight + $NotFoundWeight)) {
        return "/pedidos/9999"
    }
    if ($roll -le ($OkWeight + $NotFoundWeight + $ErrorWeight)) {
        return "/simulacao/erro"
    }
    return "/simulacao/lentidao"
}

$httpClient = [System.Net.Http.HttpClient]::new()
$httpClient.Timeout = [TimeSpan]::FromSeconds(10)

$statusCounts = @{}
$endpointCounts = @{}
$transportErrors = 0
$totalRequests = 0

$startTime = Get-Date
$deadline = $startTime.AddSeconds($DurationSeconds)

Write-Host "Inicio: $($startTime.ToString('yyyy-MM-ddTHH:mm:ssK'))"
Write-Host "Iniciando cenario '$Scenario' por ${DurationSeconds}s (intervalo=${IntervalMs}ms) em $BaseUrl"
Write-Host "Distribuicao -> 200=$OkWeight | 404=$NotFoundWeight | 500=$ErrorWeight | slow=$SlowWeight"

try {
    while ((Get-Date) -lt $deadline) {
        $path = Select-TargetPath
        $targetUrl = "$($BaseUrl.TrimEnd('/'))$path"
        $totalRequests++
        $endpointCounts[$path] = ($endpointCounts[$path] -as [int]) + 1

        try {
            $response = $httpClient.GetAsync($targetUrl).GetAwaiter().GetResult()
            $code = [string]([int]$response.StatusCode)
            $statusCounts[$code] = ($statusCounts[$code] -as [int]) + 1
            $response.Dispose()
        } catch {
            $transportErrors++
            Write-Warning "Falha inesperada de transporte em ${targetUrl}: $($_.Exception.Message)"
        }

        Start-Sleep -Milliseconds $IntervalMs
    }
} finally {
    $httpClient.Dispose()
}

$endTime = Get-Date
$elapsedSeconds = [math]::Round(($endTime - $startTime).TotalSeconds, 2)

Write-Host "`n=== Resumo do Trafego ($Scenario) ==="
Write-Host "Inicio: $($startTime.ToString('yyyy-MM-ddTHH:mm:ssK'))"
Write-Host "Termino: $($endTime.ToString('yyyy-MM-ddTHH:mm:ssK'))"
Write-Host "Duracao observada: ${elapsedSeconds}s"
Write-Host "Total de requisicoes enviadas: $totalRequests"
Write-Host "Falhas inesperadas de transporte: $transportErrors"
Write-Host "Contagem por codigo HTTP:"
foreach ($code in ($statusCounts.Keys | Sort-Object)) {
    Write-Host "  HTTP ${code}: $($statusCounts[$code])"
}
Write-Host "Contagem por endpoint:"
foreach ($ep in ($endpointCounts.Keys | Sort-Object)) {
    Write-Host "  ${ep}: $($endpointCounts[$ep])"
}
