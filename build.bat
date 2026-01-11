@echo off
REM Build script for FlowGuard Rate Limiting System

echo Building FlowGuard...
if not exist out mkdir out
javac -d out src/main/java/com/flowguard/*.java

if %ERRORLEVEL% EQU 0 (
    echo Build successful!
    echo.
    echo To run the demo:
    echo   java -cp out com.flowguard.FlowGuardDemo
) else (
    echo Build failed!
    exit /b 1
)

