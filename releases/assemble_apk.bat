@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"

set "OUT=Pivot-debug.apk"
if exist "%OUT%" del /f /q "%OUT%"
if exist "%OUT%.tmp" del /f /q "%OUT%.tmp"

set "COUNT=0"
for /f "delims=" %%F in ('dir /b /on pivot_part_*.bin 2^>nul') do (
    if !COUNT! EQU 0 (
        copy /b "%%F" "%OUT%.tmp" >nul
    ) else (
        copy /b "%OUT%.tmp"+"%%F" "%OUT%.tmp" >nul
    )
    set /a COUNT+=1
)

if !COUNT! EQU 0 (
    echo [ERROR] No pivot_part_*.bin files found in this folder.
    pause
    exit /b 1
)

move /y "%OUT%.tmp" "%OUT%" >nul
echo.
echo [OK] Assembled %OUT% from !COUNT! parts.
echo Verifying SHA-256...
certutil -hashfile "%OUT%" SHA256
type Pivot-debug.apk.sha256
echo.
pause
