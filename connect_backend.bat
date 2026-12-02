@echo off
title LinkSafe AI - Backend & Device Connector
echo ====================================================
echo  LinkSafe AI - Backend & Device Connection Manager
echo ====================================================

echo [1/4] Checking XAMPP Apache & MySQL...
tasklist /FI "IMAGENAME eq httpd.exe" 2>NUL | find /I "httpd.exe" >NUL
if %ERRORLEVEL% equ 0 (
    echo   [OK] Apache is running.
) else (
    echo   [!] Apache is NOT running. Starting Apache...
    start "" "C:\xampp\apache\bin\httpd.exe"
    timeout /t 2 /nobreak >nul
)

tasklist /FI "IMAGENAME eq mysqld.exe" 2>NUL | find /I "mysqld.exe" >NUL
if %ERRORLEVEL% equ 0 (
    echo   [OK] MySQL is running.
) else (
    echo   [!] MySQL is NOT running. Please start MySQL in XAMPP Control Panel.
)

echo.
echo [2/4] Checking Python FastAPI ML & AI Agent Service (Port 8000)...
netstat -ano | findstr :8000 | findstr LISTENING >NUL
if %ERRORLEVEL% equ 0 (
    echo   [OK] Python FastAPI ML & AI Agent service is running on port 8000.
) else (
    echo   [*] Starting Python FastAPI ML & AI Agent engine...
    start "LinkSafe AI ML Engine" cmd /k "cd /d \"%~dp0backend\" && python -m uvicorn main:app --host 127.0.0.1 --port 8000"
    timeout /t 3 /nobreak >nul
)

echo.
echo [3/4] Setting up ADB port forwarding (bypasses Windows Firewall)...
set ADB="%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
if not exist %ADB% set ADB=adb

%ADB% devices
%ADB% reverse tcp:8080 tcp:80
%ADB% reverse tcp:80 tcp:80

echo.
echo [4/4] Testing LinkSafe AI REST API...
curl -s -o nul -w "  Response Code: %%{http_code}\n" http://localhost/linksafe_api/api/dashboard
if %ERRORLEVEL% equ 0 (
    echo   [OK] Backend REST API is responsive!
) else (
    echo   [!] Backend test call completed.
)

echo.
echo ====================================================
echo  Ready! Run or reload the app in Android Studio.
echo ====================================================
pause
