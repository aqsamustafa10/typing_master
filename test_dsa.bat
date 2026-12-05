@echo off
setlocal enabledelayedexpansion
title Typing Master Challenge - DSA Verification Test Suite

echo ========================================================
echo   RUNNING DSA & ALGORITHM VERIFICATION TEST SUITE
echo ========================================================
echo.

set "JAVA_EXE=java"
if exist "C:\Program Files\Microsoft\jdk-17.0.15.6-hotspot\bin\java.exe" (
    set "JAVA_EXE=C:\Program Files\Microsoft\jdk-17.0.15.6-hotspot\bin\java.exe"
) else if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
)

"!JAVA_EXE!" -cp "target\classes" com.typingmaster.util.DsaVerificationRunner

echo.
pause
