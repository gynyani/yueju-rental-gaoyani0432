# 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
# start-api.ps1：启动悦居后端；-Rebuild 会先执行 Maven package
param(
    [switch]$Rebuild
)

$ErrorActionPreference = 'Stop'
$ProjectRoot = Split-Path -Parent $PSScriptRoot
$ServerRoot = Join-Path $ProjectRoot 'server'
$JavaHome = 'E:\Web\ideaIU-2023.1\IntelliJ IDEA 2023.1\jbr'
$Maven = 'E:\Web\ideaIU-2023.1\IntelliJ IDEA 2023.1\plugins\maven\lib\maven3\bin\mvn.cmd'
$Jar = Join-Path $ServerRoot 'target\yueju-rental-server-3.0.0.jar'

if (-not (Test-Path $JavaHome)) {
    throw "JAVA_HOME 不存在：$JavaHome"
}

$env:JAVA_HOME = $JavaHome
$env:PATH = "$JavaHome\bin;$env:PATH"

$listener = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue
if ($listener) {
    Write-Host "端口 8080 已被 PID $($listener.OwningProcess) 占用；如要重启请先停止该进程。" -ForegroundColor Yellow
    exit 1
}

if ($Rebuild -or -not (Test-Path $Jar)) {
    Write-Host '[start-api] Maven package ...' -ForegroundColor Cyan
    & $Maven -f (Join-Path $ServerRoot 'pom.xml') -q -DskipTests package
    if ($LASTEXITCODE -ne 0) { throw 'Maven 构建失败' }
}

New-Item -ItemType Directory -Force -Path (Join-Path $ServerRoot 'logs') | Out-Null
$stdout = Join-Path $ServerRoot 'logs\app.out.log'
$stderr = Join-Path $ServerRoot 'logs\app.err.log'
Start-Process -FilePath (Join-Path $JavaHome 'bin\java.exe') `
    -ArgumentList '-jar', 'target\yueju-rental-server-3.0.0.jar' `
    -WorkingDirectory $ServerRoot `
    -RedirectStandardOutput $stdout `
    -RedirectStandardError $stderr `
    -WindowStyle Hidden

Write-Host '[start-api] 已启动，等待端口 8080 ...' -ForegroundColor Cyan
for ($i = 0; $i -lt 30; $i++) {
    Start-Sleep -Milliseconds 500
    $ready = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue
    if ($ready) {
        Write-Host "[start-api] OK  http://localhost:8080/api  (PID $($ready.OwningProcess))" -ForegroundColor Green
        exit 0
    }
}
Write-Host '[start-api] 启动超时，请查看 server\logs\app.out.log' -ForegroundColor Red
exit 1
