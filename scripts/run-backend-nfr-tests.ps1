#!/usr/bin/env pwsh
<#
Run backend NFR tests in backend\tests\nfr\

Usage:
  .\scripts\run-backend-nfr-tests.ps1

NOTE ON EXECUTION POLICY:
  Windows blocks script execution by default. If running this script fails
  with a message about execution policies, either:
    - run once: Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
    - or launch with: pwsh -ExecutionPolicy Bypass -File .\scripts\run-backend-nfr-tests.ps1
#>

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$Root = (Resolve-Path (Join-Path (Split-Path -Parent $MyInvocation.MyCommand.Path) '..')).Path
$BackendDir = Join-Path $Root 'backend'
$NfrDir = Join-Path $BackendDir 'tests\nfr'

function Info($msg) { Write-Host "==> $msg" -ForegroundColor Blue }
function Warn($msg) { Write-Host "WARN: $msg" -ForegroundColor Yellow }
function Die($msg)  { Write-Host "ERROR: $msg" -ForegroundColor Red; exit 1 }

function HasTestFiles($dir, $pattern) {
    if (-not (Test-Path $dir)) { return $false }
    $match = Get-ChildItem -Path $dir -Filter $pattern -Recurse -File -ErrorAction SilentlyContinue |
        Select-Object -First 1
    return [bool]$match
}

# ---------------------------------------------------------------------------
# Discover backend NFR tests
# ---------------------------------------------------------------------------

if ((Test-Path $NfrDir) -and (HasTestFiles $NfrDir '*.test.ts')) {
    # proceed
}
elseif (Test-Path $NfrDir) {
    Warn "Skipping backend NFR tests: no *.test.ts files in backend\tests\nfr\ yet."
    exit 0
}
else {
    Warn "Skipping backend NFR tests: backend\tests\nfr\ not found yet."
    exit 0
}

if (-not (Get-Command node -ErrorAction SilentlyContinue)) { Die "Node.js not found." }
if (-not (Get-Command npm -ErrorAction SilentlyContinue))  { Die "npm not found." }

if (-not (Test-Path (Join-Path $BackendDir 'node_modules'))) {
    Info "Installing backend dependencies ..."
    Push-Location $BackendDir
    try {
        npm install
        if ($LASTEXITCODE -ne 0) { Die "npm install failed." }
    }
    finally {
        Pop-Location
    }
}

# Uses TEST_MONGODB_URI if set; otherwise starts docker-compose.test.yml and stops it on exit.
$TestCompose = Join-Path $Root 'docker-compose.test.yml'
$StartedMongo = $false
if ($env:TEST_MONGODB_URI) {
    Info "Using MongoDB at $($env:TEST_MONGODB_URI)"
}
else {
    if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
        Die "Docker not found. Install it, or start a MongoDB and set TEST_MONGODB_URI."
    }
    Info "Starting a throwaway MongoDB (docker-compose.test.yml)..."
    docker compose -f $TestCompose up -d --wait
    if ($LASTEXITCODE -ne 0) { Die "Could not start the test MongoDB." }
    $StartedMongo = $true
    $env:TEST_MONGODB_URI = 'mongodb://127.0.0.1:27018/?directConnection=true'
}

Info "Running backend NFR tests (tests/nfr/) ..."
Push-Location $BackendDir
try {
    npm test -- tests/nfr/
    if ($LASTEXITCODE -ne 0) { Die "Backend NFR tests failed." }
}
finally {
    Pop-Location
    if ($StartedMongo) { docker compose -f $TestCompose down | Out-Null }
}

Write-Host ""
Info "Backend NFR tests finished."
