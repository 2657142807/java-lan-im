@echo off
setlocal
cd /d "%~dp0"

if exist "%JAVA_HOME%\bin\java.exe" set "PATH=%JAVA_HOME%\bin;%PATH%"

if not exist "out\com\cumt\lanim\server\ServerMain.class" (
    echo [ERROR] The program has not been compiled yet.
    echo Please double-click build.bat first, then run this file again.
    pause
    exit /b 1
)

where java >nul 2>nul
if errorlevel 1 (
    echo [ERROR] java was not found.
    echo Please install JDK 17 or later, then add its bin folder to PATH,
    echo or set JAVA_HOME to the JDK installation folder.
    echo Current JAVA_HOME: %JAVA_HOME%
    pause
    exit /b 1
)

echo Starting LAN-IM server...
echo Keep this window open while clients are connected.
java -Dfile.encoding=UTF-8 -cp out com.cumt.lanim.server.ServerMain
if errorlevel 1 (
    echo.
    echo [ERROR] The server stopped with an error. Please read the messages above.
    pause
)
