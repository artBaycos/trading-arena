@echo off
setlocal EnableExtensions DisableDelayedExpansion

cd /d "%~dp0"

title Trading Arena - Launcher
color 06

echo ==========================================
echo        TRADING ARENA - ENVIRONMENT
echo ==========================================
echo.

REM JAVA
set "JAVA_HOME=C:\Program Files\Java\jdk-21.0.12.1"
set "PATH=%JAVA_HOME%\bin;%PATH%"
set "ARENA_EQUITY_ENABLED=true"

REM LOAD ENVIRONMENT
echo [1/6] Loading environment variables...

if not exist ".env" (
    echo ERROR: .env file not found.
    goto error
)

for /f "usebackq eol=# tokens=1,* delims==" %%A in (".env") do (
    set "%%A=%%B"
)

REM TRADING CONFIGURATION
set "ARENA_TRADING_ENABLED=true"
set "ARENA_TRADING_INTERVAL_MS=3600000"
set "ARENA_TRADING_INITIAL_DELAY_MS=10000"

REM DOCKER
echo [2/6] Checking Docker...

docker info >nul 2>&1

if errorlevel 1 (
    echo Starting Docker Desktop...
    start "" "%ProgramFiles%\Docker\Docker\Docker Desktop.exe"
)

set /a attempts=0

:wait_docker
docker info >nul 2>&1
if not errorlevel 1 goto docker_ready

set /a attempts+=1
if %attempts% GEQ 60 goto error

timeout /t 5 /nobreak >nul
goto wait_docker

:docker_ready
echo Docker is ready.

REM POSTGRESQL
echo [3/6] Starting PostgreSQL...

docker compose up -d --wait
if errorlevel 1 goto error

REM BACKEND
echo [4/6] Starting Kotlin backend...

start "Trading Arena - Backend" cmd /k "gradlew.bat bootRun --args=--spring.profiles.active=postgres,live,llm"

REM HEALTH CHECK
echo [5/6] Waiting for backend...

set /a attempts=0

:wait_backend
powershell -NoProfile -Command "try { $r = Invoke-RestMethod 'http://localhost:8080/actuator/health' -TimeoutSec 3; if ($r.status -eq 'UP') { exit 0 }; exit 1 } catch { exit 1 }"

if not errorlevel 1 goto backend_ready

set /a attempts+=1
if %attempts% GEQ 60 goto error

timeout /t 5 /nobreak >nul
goto wait_backend

:backend_ready
echo Backend is online.

REM FRONTEND
echo [6/6] Starting Angular terminal...

if not exist "frontend\node_modules" (
    pushd frontend
    call npm ci
    if errorlevel 1 (
        popd
        goto error
    )
    popd
)

start "Trading Arena - Frontend" /D "%~dp0frontend" cmd /k "npm start"

echo.
echo ==========================================
echo          TRADING ARENA ONLINE
echo ==========================================
echo.
echo Backend:  http://localhost:8080
echo Frontend: http://localhost:4200
echo Trading:  ENABLED
echo Interval: 60 minutes
echo Mode:     PAPER TRADING
echo.

timeout /t 10 /nobreak >nul

start "" "http://localhost:4200"

pause
exit /b 0

:error
echo.
echo ERROR: Environment startup failed.
echo Check Docker, Java and application logs.
pause
exit /b 1