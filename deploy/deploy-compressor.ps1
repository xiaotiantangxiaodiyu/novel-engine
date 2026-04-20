param(
    [string]$Tag = ""
)

$ErrorActionPreference = "Stop"

$repoRoot = Split-Path -Parent $PSScriptRoot
Set-Location $repoRoot

if (Test-Path ".env") {
    Get-Content ".env" | ForEach-Object {
        if ($_ -match '^\s*#' -or $_ -notmatch '=') { return }
        $parts = $_.Split('=', 2)
        $key = $parts[0].Trim()
        $value = $parts[1].Trim()
        if ($key) { Set-Item -Path ("Env:" + $key) -Value $value }
    }
}

if ($Tag -and $Tag.Trim().Length -gt 0) {
    $env:COMPRESSOR_TAG = $Tag.Trim()
}

Write-Host "Using GHCR_OWNER=$($env:GHCR_OWNER)" -ForegroundColor Cyan
Write-Host "Using COMPRESSOR_TAG=$($env:COMPRESSOR_TAG)" -ForegroundColor Cyan

if (-not $env:GHCR_OWNER -or -not $env:COMPRESSOR_TAG) {
    throw "GHCR_OWNER / COMPRESSOR_TAG 未设置。请先复制 .env.example 为 .env，或在当前终端设置环境变量。"
}

Write-Host "Pulling compressor image..." -ForegroundColor Green
docker compose -f deploy/docker-compose.yml pull compressor

Write-Host "Restarting compressor container..." -ForegroundColor Green
docker compose -f deploy/docker-compose.yml up -d compressor

Write-Host "Showing compressor status..." -ForegroundColor Green
docker compose -f deploy/docker-compose.yml ps compressor

Write-Host "Tail recent compressor logs..." -ForegroundColor Green
docker logs --tail 60 novel-compressor
