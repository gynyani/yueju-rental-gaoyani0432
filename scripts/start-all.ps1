# 姓名：高亚妮 | 学号：24001010432 | 时间：2026-12-10
# start-all.ps1：一键启动 MySQL 检查 + 后端 8080 + 前端 5173，并打开浏览器
# 供根目录「启动悦居.bat」双击调用，也可单独运行
$ErrorActionPreference = 'Continue'
$ProjectRoot = Split-Path -Parent $PSScriptRoot

function Test-Port($port) {
    return [bool](Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue)
}

Write-Host "==== 悦居租房 一键启动 ====" -ForegroundColor Cyan

# 找 node：优先系统 PATH，跳过沙箱自带的那份；找不到再试常见安装位置
function Find-Node() {
    $list = Get-Command node -All -ErrorAction SilentlyContinue |
        Where-Object { $_.Source -and $_.Source -notlike '*sandbox_runtime*' -and $_.Source -notlike '*\Doubao\*' }
    if ($list) { return $list[0].Source }
    foreach ($p in @('E:\Web\node.exe', 'E:\ClaudeTools\nodejs\node.exe',
            "$env:ProgramFiles\nodejs\node.exe", "${env:ProgramFiles(x86)}\nodejs\node.exe",
            "$env:LOCALAPPDATA\Programs\nodejs\node.exe")) {
        if (Test-Path $p) { return $p }
    }
    return $null
}

# 1. MySQL
if (Test-Port 3306) {
    Write-Host "[1/3] MySQL 3306 正常" -ForegroundColor Green
} else {
    Write-Host "[1/3] MySQL 没起来（3306 未监听）。请先启动 MySQL 服务，后端连不上数据库会启动失败。" -ForegroundColor Yellow
}

# 2. 后端 8080
if (Test-Port 8080) {
    Write-Host "[2/3] 后端 8080 已在运行" -ForegroundColor Green
} else {
    Write-Host "[2/3] 正在启动后端 ..." -ForegroundColor Cyan
    & (Join-Path $PSScriptRoot 'start-api.ps1')
}

# 3. 前端 5173
if (Test-Port 5173) {
    Write-Host "[3/3] 前端 5173 已在运行" -ForegroundColor Green
} else {
    Write-Host "[3/3] 正在启动前端静态服务 ..." -ForegroundColor Cyan
    $node = Find-Node
    if (-not $node) {
        Write-Host "[3/3] 找不到 Node.js，前端起不来。请安装 Node.js（或用浏览器直接打开 http://localhost:5173 前先手动启动）。" -ForegroundColor Red
    } else {
        Write-Host "      使用 node: $node" -ForegroundColor DarkGray
        $serve = Join-Path $PSScriptRoot 'serve.mjs'
        New-Item -ItemType Directory -Force -Path (Join-Path $ProjectRoot 'server\logs') | Out-Null
        Start-Process -FilePath $node -ArgumentList ('"' + $serve + '"') -WorkingDirectory $ProjectRoot `
            -RedirectStandardOutput (Join-Path $ProjectRoot 'server\logs\web.out.log') `
            -RedirectStandardError (Join-Path $ProjectRoot 'server\logs\web.err.log') `
            -WindowStyle Hidden
        for ($i = 0; $i -lt 12; $i++) {
            Start-Sleep -Milliseconds 500
            if (Test-Port 5173) { break }
        }
    }
}

# 4. 等待前端可用再开浏览器
$ok = $false
for ($i = 0; $i -lt 20; $i++) {
    try {
        $r = Invoke-WebRequest -Uri 'http://localhost:5173/index.html' -UseBasicParsing -TimeoutSec 3
        if ($r.StatusCode -eq 200) { $ok = $true; break }
    } catch { Start-Sleep -Milliseconds 500 }
}

Write-Host ''
if ($ok) {
    Write-Host "启动完成，正在打开浏览器 ..." -ForegroundColor Green
    Write-Host "首页     http://localhost:5173/index.html"
    Write-Host "找房     http://localhost:5173/houses.html"
    Write-Host "后台     http://localhost:5173/admin.html   (admin / 123456)"
    Write-Host "接口     http://localhost:8080/api"
    Start-Process 'http://localhost:5173/index.html'
} else {
    Write-Host "前端没起来，看日志：server\logs\web.err.log" -ForegroundColor Red
    Write-Host "如果提示 node 不是内部命令，说明 Node.js 没装或没进 PATH。" -ForegroundColor Yellow
}
Write-Host ''
Write-Host "提示：关闭这个窗口不会停服务；要停服务请运行 停止悦居.bat" -ForegroundColor DarkGray