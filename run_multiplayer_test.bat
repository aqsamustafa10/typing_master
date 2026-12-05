@echo off
setlocal enabledelayedexpansion
title Typing Master - Multiplayer Local Test

echo ============================================================
echo   TYPING MASTER CHALLENGE - MULTIPLAYER LOCAL TEST
echo   This opens TWO instances to test on same machine
echo ============================================================
echo.
echo [INFO] Instance 1 (HOST):  Click "Create Challenge", note the code
echo [INFO] Instance 2 (GUEST): Enter that code, click "Join Challenge"
echo.

rem Detect Java executable
set "JAVA_EXE=java"
if exist "C:\Program Files\Microsoft\jdk-17.0.15.6-hotspot\bin\java.exe" (
    set "JAVA_EXE=C:\Program Files\Microsoft\jdk-17.0.15.6-hotspot\bin\java.exe"
) else if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
)

rem Check compiled classes exist
if not exist "target\classes\com\typingmaster\TypingMasterApp.class" (
    echo [ERROR] Project not compiled! Run run.bat first or compile with Maven.
    pause
    exit /b 1
)

echo [INFO] Launching Instance 1 (Host)...
start "Typing Master - HOST" "!JAVA_EXE!" --module-path "lib" --add-modules javafx.controls,javafx.fxml -cp "target\classes;src\main\resources" com.typingmaster.TypingMasterApp

timeout /t 2 /nobreak >nul

echo [INFO] Launching Instance 2 (Guest)...
start "Typing Master - GUEST" "!JAVA_EXE!" --module-path "lib" --add-modules javafx.controls,javafx.fxml -cp "target\classes;src\main\resources" com.typingmaster.TypingMasterApp

echo.
echo [SUCCESS] Both instances launched!
echo.
echo HOW TO TEST:
echo   1. In HOST window: Go to "Multiplayer Race" tab, enter name, click "Create Challenge"
echo   2. Note the 8-character room code shown (e.g. 7F2A4B3C)
echo   3. In GUEST window: Go to "Multiplayer Race" tab, paste the code, click "Join"
echo   4. Both players type the same paragraph - highest WPM wins!
echo.
echo NOTE: Room code encodes your LAN IP. For local test, it auto-connects to 127.0.0.1
echo.
pause
exit /b 0

