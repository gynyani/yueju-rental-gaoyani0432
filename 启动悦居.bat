@echo off
chcp 65001 >nul
cd /d "%~dp0"
echo Starting Yueju Rental (backend 8080 + frontend 5173) ...
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start-all.ps1"
echo.
pause