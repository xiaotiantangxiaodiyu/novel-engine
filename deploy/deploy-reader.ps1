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
    $env:READER_TAG = $Tag.Trim()
}

Write-Host "Using GHCR_OWNER=$($env:GHCR_OWNER)" -ForegroundColor Cyan
Write-Host "Using READER_TAG=$($env:READER_TAG)" -ForegroundColor Cyan

if (-not $env:GHCR_OWNER -or -not $env:READER_TAG) {
    throw "GHCR_OWNER / READER_TAG 未设置。请先复制 .env.example 为 .env，或在当前终端设置环境变量。"
}

docker compose -f deploy/docker-compose.yml pull reader
docker compose -f deploy/docker-compose.yml up -d reader
docker compose -f deploy/docker-compose.yml ps reader
docker logs --tail 60 novel-reader
