@echo off
REM Build script for eMASSer Java CLI on Windows

echo Building eMASSer Java CLI...

REM Check if Maven is installed
where mvn >nul 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo ERROR: Maven is not installed or not in PATH
    echo Please install Maven from https://maven.apache.org/download.cgi
    exit /b 1
)

REM Clean and build
echo Cleaning previous builds...
call mvn clean

echo Compiling and packaging...
call mvn package -DskipTests

if %ERRORLEVEL% EQU 0 (
    echo.
    echo Build successful!
    echo JAR file location: target\emasser-1.0.0.jar
    echo.
    echo To run the application:
    echo   java -jar target\emasser-1.0.0.jar [command]
    echo.
    echo To create a Windows executable, run: build-exe.bat
) else (
    echo.
    echo Build failed! Check the errors above.
    exit /b 1
)
