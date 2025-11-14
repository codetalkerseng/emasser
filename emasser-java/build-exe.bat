@echo off
REM Build Windows executable using jpackage
REM Requires Java 14+ with jpackage tool

echo Building Windows executable for eMASSer...

REM Check if Java is installed
where java >nul 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo ERROR: Java is not installed or not in PATH
    exit /b 1
)

REM Check Java version (need 14+)
java -version 2>&1 | findstr /R "version.*1[4-9]\." >nul
if %ERRORLEVEL% NEQ 0 (
    java -version 2>&1 | findstr /R "version.*[2-9][0-9]\." >nul
    if %ERRORLEVEL% NEQ 0 (
        echo ERROR: Java 14 or higher is required for jpackage
        exit /b 1
    )
)

REM First build the JAR if not exists
if not exist "target\emasser-1.0.0.jar" (
    echo JAR file not found. Building first...
    call build.bat
    if %ERRORLEVEL% NEQ 0 exit /b 1
)

REM Create app directory
if not exist "target\app" mkdir target\app
copy target\emasser-1.0.0.jar target\app\

REM Build Windows executable
echo Creating Windows executable...
jpackage ^
  --input target/app ^
  --name emasser ^
  --main-jar emasser-1.0.0.jar ^
  --main-class org.mitre.emasser.cli.EmasserCLI ^
  --type exe ^
  --win-console ^
  --app-version 1.0.0 ^
  --vendor "MITRE" ^
  --description "eMASSer CLI for Windows" ^
  --dest target/dist

if %ERRORLEVEL% EQU 0 (
    echo.
    echo Windows executable created successfully!
    echo Location: target\dist\emasser-1.0.0.exe
    echo.
    echo You can now run: target\dist\emasser-1.0.0.exe
) else (
    echo.
    echo Failed to create executable. Make sure you have Java 14+ with jpackage.
    exit /b 1
)
