@echo off
REM Run Script for Java Chat Application
REM This script starts the chat server

echo.
echo ========================================
echo Java Chat Application - Server
echo ========================================
echo.

REM Check if JAR file exists
if not exist "target\java-chat-application-1.0.jar" (
    echo ERROR: JAR file not found!
    echo Please run build.bat first
    pause
    exit /b 1
)

echo Starting Chat Server...
echo.
echo Server is running on:
echo - WebSocket: localhost:9999
echo - HTTP: http://localhost:8080
echo.
echo Open http://localhost:8080 in your browser to use the chat application
echo.
echo Press Ctrl+C to stop the server
echo.

REM Run the application
java -jar target\java-chat-application-1.0.jar

pause
