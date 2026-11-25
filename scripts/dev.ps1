# 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
# dev.ps1：一键启动后端 + 前端静态服务，并打开浏览器
$ErrorActionPreference = 'Stop'
$ProjectRoot = Split-Path -Parent $PSScriptRoot

$listener = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue
if (-not $listener) {
    & (Join-Path $PSScriptRoot 'start-api.ps1')
} else {
    Write-Host "[dev] 后端已在 8080 运行 (PID $($listener.OwningProcess))" -ForegroundColor Green
}

$front = Get-NetTCPConnection -LocalPort 5173 -State Listen -ErrorAction SilentlyContinue
if (-not $front) {
    $serve = Join-Path $PSScriptRoot 'serve.mjs'
    Start-Process -FilePath 'node' -ArgumentList ('"' + $serve + '"') -WorkingDirectory $ProjectRoot -WindowStyle Hidden
    Start-Sleep -Seconds 2
    Write-Host '[dev] 前端静态服务已启动 http://localhost:5173' -ForegroundColor Green
} else {
    Write-Host '[dev] 前端已在 5173 运行' -ForegroundColor Green
}

Start-Process 'http://localhost:5173/index.html'
Write-Host '[dev] 已打开首页；管理后台 http://localhost:5173/admin.html' -ForegroundColor Cyan
