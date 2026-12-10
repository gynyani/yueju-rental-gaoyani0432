@echo off
chcp 65001 >nul
echo Stopping Yueju Rental services on port 8080 and 5173 ...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ports=8080,5173; foreach($p in $ports){ $c=Get-NetTCPConnection -LocalPort $p -State Listen -ErrorAction SilentlyContinue; if($c){ foreach($pid in ($c.OwningProcess | Select-Object -Unique)){ $n=(Get-Process -Id $pid -ErrorAction SilentlyContinue).ProcessName; Write-Host ('  port ' + $p + ' -> ' + $n + ' (PID ' + $pid + ') stopped'); Stop-Process -Id $pid -Force -ErrorAction SilentlyContinue } } else { Write-Host ('  port ' + $p + ' not running') } }"
echo Done.
pause