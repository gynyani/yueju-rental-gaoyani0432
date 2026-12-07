# 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
# start-api.ps1：启动悦居后端；-Rebuild 会先执行 Maven package
param(
    [switch]$Rebuild
)

$ErrorActionPreference = 'Stop'
$ProjectRoot = Split-Path -Parent $PSScriptRoot
$ServerRoot = Join-Path $ProjectRoot 'server'
$BundledJbr = 'E:\Web\ideaIU-2023.1\IntelliJ IDEA 2023.1\jbr'
$BundledMaven = 'E:\Web\ideaIU-2023.1\IntelliJ IDEA 2023.1\plugins\maven\lib\maven3\bin\mvn.cmd'
$Jar = Join-Path $ServerRoot 'target\yueju-rental-server-3.0.0.jar'

# 依次尝试：JAVA_HOME → IDEA 自带 JBR → PATH 中的 java；前三者都可能为空或失效
$JavaHome = $null
if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\java.exe'))) {
    $JavaHome = $env:JAVA_HOME
}
if (-not $JavaHome -and (Test-Path (Join-Path $BundledJbr 'bin\java.exe'))) {
    $JavaHome = $BundledJbr
}
if (-not $JavaHome) {
    $javaCmd = Get-Command java -ErrorAction SilentlyContinue
    if ($javaCmd) { $JavaHome = Split-Path -Parent (Split-Path -Parent $javaCmd.Source) }
}
if (-not $JavaHome -or -not (Test-Path (Join-Path $JavaHome 'bin\java.exe'))) {
    throw '未找到 JDK 17：请设置有效的 JAVA_HOME，或把 java 加入 PATH'
}

$env:JAVA_HOME = $JavaHome
$env:PATH = "$JavaHome\bin;$env:PATH"

$Maven = (Get-Command mvn -ErrorAction SilentlyContinue).Source
if (-not $Maven -and (Test-Path $BundledMaven)) { $Maven = $BundledMaven }

# 读取 server\.env（本地密钥文件，已被 .gitignore 忽略）：KEY=VALUE，跳过 # 注释与空值
$EnvFile = Join-Path $ServerRoot '.env'
if (Test-Path $EnvFile) {
    Get-Content -LiteralPath $EnvFile | ForEach-Object {
        $line = $_.Trim()
        if ($line -and -not $line.StartsWith('#') -and $line -match '^([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*)$') {
            $name = $Matches[1]
            $value = $Matches[2].Trim().Trim('"').Trim("'")
            if ($value) { Set-Item -Path ("env:$name") -Value $value }
        }
    }
    $llmReady = [bool]$env:SILICONFLOW_API_KEY
    $llmState = if ($llmReady) { '已配置' } else { '未配置（走本地降级）' }
    Write-Host "[start-api] 已加载 server\.env，大模型 API Key $llmState" -ForegroundColor Cyan
}

$listener = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue
if ($listener) {
    Write-Host "端口 8080 已被 PID $($listener.OwningProcess) 占用；如要重启请先停止该进程。" -ForegroundColor Yellow
    exit 1
}

if ($Rebuild -or -not (Test-Path $Jar)) {
    if (-not $Maven) { throw '未找到 Maven：请把 mvn 加入 PATH，或安装 IDEA 内置 Maven' }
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
