@echo off
setlocal
cd /d "%~dp0"

rem Prefer the JDK pointed to by JAVA_HOME, then fall back to PATH.
if exist "%JAVA_HOME%\bin\javac.exe" set "PATH=%JAVA_HOME%\bin;%PATH%"
if exist "%JAVA_HOME%\bin\java.exe" set "PATH=%JAVA_HOME%\bin;%PATH%"

where javac >nul 2>nul
if errorlevel 1 (
    echo [ERROR] javac was not found.
    echo Please install JDK 17 or later, then add its bin folder to PATH,
    echo or set JAVA_HOME to the JDK installation folder.
    echo Current JAVA_HOME: %JAVA_HOME%
    pause
    exit /b 1
)

if not exist out mkdir out

echo Compiling Java sources, please wait...
"%SystemRoot%\System32\WindowsPowerShell\v1.0\powershell.exe" -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; $files = Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { $_.FullName }; if (-not $files) { Write-Host '[ERROR] No .java files found under src'; exit 1 }; & javac -encoding UTF-8 -d out $files; exit $LASTEXITCODE"
if errorlevel 1 (
    echo.
    echo [ERROR] Compilation failed. Please read the messages above.
    pause
    exit /b 1
)

echo.
echo [OK] Compilation finished. Class files are in the "out" folder.
echo You can now double-click run-server.bat and run-client.bat.
pause
