@echo off
setlocal enabledelayedexpansion
title Typing Master Challenge - Launching

echo ========================================================
echo   TYPING MASTER CHALLENGE - DSA EDITION
echo ========================================================
echo.

rem Detect Java executable
set "JAVA_EXE=java"
if exist "C:\Program Files\Microsoft\jdk-17.0.15.6-hotspot\bin\java.exe" (
    set "JAVA_EXE=C:\Program Files\Microsoft\jdk-17.0.15.6-hotspot\bin\java.exe"
) else if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
)

rem Check if classes exist, if not compile
if not exist "target\classes\com\typingmaster\TypingMasterApp.class" (
    echo [INFO] Compiling project...
    if not exist "target\classes" mkdir "target\classes"
    javac -d "target\classes" --module-path "lib" --add-modules javafx.controls,javafx.fxml -sourcepath "src\main\java" "src\main\java\com\typingmaster\TypingMasterApp.java"
    xcopy /E /I /Y "src\main\resources\*" "target\classes\" >nul 2>&1
)

echo [INFO] Starting Typing Master Desktop Application...
start "" "!JAVA_EXE!" --module-path "lib" --add-modules javafx.controls,javafx.fxml -cp "target\classes;src\main\resources" com.typingmaster.TypingMasterApp

echo [SUCCESS] Application launched!
exit /b 0
