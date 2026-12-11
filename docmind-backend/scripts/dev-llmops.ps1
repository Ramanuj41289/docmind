param(
    [Parameter(Mandatory = $true)]
    [ValidateSet("up", "down", "eval", "smoke")]
    [string]$Action
)

$ErrorActionPreference = "Stop"

$repoRoot = Split-Path -Parent $PSScriptRoot
Set-Location $repoRoot

function Invoke-InfraUp {
    docker compose -f infra/docker-compose.yml up -d --build
}

function Invoke-InfraDown {
    docker compose -f infra/docker-compose.yml down
}

function Invoke-EvalGate {
    if (-not $env:EVAL_BASE_URL) {
        $env:EVAL_BASE_URL = "http://localhost:8081"
    }
    if (-not $env:EVAL_BEARER_TOKEN) {
        throw "EVAL_BEARER_TOKEN is required for eval gate."
    }

    .\mvnw.cmd -Dtest=RagEvalGateTest test
}

function Invoke-Smoke {
    try {
        $health = Invoke-RestMethod -Method Get -Uri "http://localhost:8081/actuator/health" -TimeoutSec 10
        Write-Host "Health status:" ($health.status)
    }
    catch {
        throw "Smoke check failed. Ensure the app is running on http://localhost:8081"
    }
}

switch ($Action) {
    "up" { Invoke-InfraUp }
    "down" { Invoke-InfraDown }
    "eval" { Invoke-EvalGate }
    "smoke" { Invoke-Smoke }
}
