@echo off
setlocal

set "JAVA_VERSION="
for /f "tokens=3" %%V in ('java -version 2^>^&1 ^| findstr /i "version"') do set "JAVA_VERSION=%%~V"
if not defined JAVA_VERSION goto install
for /f "tokens=1 delims=." %%M in ("%JAVA_VERSION%") do set "JAVA_MAJOR=%%M"
if not defined JAVA_MAJOR goto install
if %JAVA_MAJOR% GEQ 25 goto alreadyInstalled

:install
where winget >nul 2>&1
if errorlevel 1 goto noWinget

echo Installing Eclipse Temurin JDK 25. Internet access required.
winget install --exact --id EclipseAdoptium.Temurin.25.JDK --accept-source-agreements --accept-package-agreements
if errorlevel 1 goto installFailed

echo.
echo Java 25 installed. You can now launch Shimeji-ee.exe.
pause
exit /b 0

:alreadyInstalled
echo Java %JAVA_VERSION% is already installed.
echo You can launch Shimeji-ee.exe now.
pause
exit /b 0

:noWinget
echo Windows Package Manager is missing. Install App Installer from the Microsoft Store, then run this file again.
pause
exit /b 1

:installFailed
echo Java 25 installation failed. Check the WinGet message above, then try again.
pause
exit /b 1
