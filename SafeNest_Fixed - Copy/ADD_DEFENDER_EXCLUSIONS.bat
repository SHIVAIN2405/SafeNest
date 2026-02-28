@echo off
:: SafeNest - Windows Defender Exclusion Setup Script
:: Run this as Administrator to automatically add folder exclusions

echo ========================================
echo SafeNest - Windows Defender Exclusions
echo ========================================
echo.
echo This script will add the following folders to Windows Defender exclusions:
echo.
echo 1. Your SafeNest project folder
echo 2. Android SDK folder
echo 3. Android Studio configuration folder
echo 4. Gradle cache folder
echo 5. Android user folder
echo.
echo This will significantly improve Android Studio performance!
echo.
echo IMPORTANT: You must run this as Administrator
echo.
pause

:: Check for admin privileges
net session >nul 2>&1
if %errorLevel% neq 0 (
    echo.
    echo ERROR: This script must be run as Administrator!
    echo.
    echo Right-click this file and select "Run as administrator"
    echo.
    pause
    exit /b 1
)

echo.
echo Adding Windows Defender exclusions...
echo.

:: Add project folder
set PROJECT_PATH=%USERPROFILE%\AndroidStudioProjects\SafeNest_Fixed
echo Adding: %PROJECT_PATH%
powershell -Command "Add-MpPreference -ExclusionPath '%PROJECT_PATH%'" 2>nul
if %errorLevel% equ 0 (echo ✓ Added successfully) else (echo ! Failed or already exists)

:: Add Android SDK
set SDK_PATH=%LOCALAPPDATA%\Android\Sdk
echo Adding: %SDK_PATH%
powershell -Command "Add-MpPreference -ExclusionPath '%SDK_PATH%'" 2>nul
if %errorLevel% equ 0 (echo ✓ Added successfully) else (echo ! Failed or already exists)

:: Add Android Studio config
set STUDIO_PATH=%LOCALAPPDATA%\Google\AndroidStudio2025.2.3
echo Adding: %STUDIO_PATH%
powershell -Command "Add-MpPreference -ExclusionPath '%STUDIO_PATH%'" 2>nul
if %errorLevel% equ 0 (echo ✓ Added successfully) else (echo ! Failed or already exists)

:: Add Gradle cache
set GRADLE_PATH=%USERPROFILE%\.gradle
echo Adding: %GRADLE_PATH%
powershell -Command "Add-MpPreference -ExclusionPath '%GRADLE_PATH%'" 2>nul
if %errorLevel% equ 0 (echo ✓ Added successfully) else (echo ! Failed or already exists)

:: Add Android user folder
set ANDROID_PATH=%USERPROFILE%\.android
echo Adding: %ANDROID_PATH%
powershell -Command "Add-MpPreference -ExclusionPath '%ANDROID_PATH%'" 2>nul
if %errorLevel% equ 0 (echo ✓ Added successfully) else (echo ! Failed or already exists)

:: Add platform-tools
set PLATFORM_TOOLS=%LOCALAPPDATA%\Android\Sdk\platform-tools
echo Adding: %PLATFORM_TOOLS%
powershell -Command "Add-MpPreference -ExclusionPath '%PLATFORM_TOOLS%'" 2>nul
if %errorLevel% equ 0 (echo ✓ Added successfully) else (echo ! Failed or already exists)

:: Add build-tools
set BUILD_TOOLS=%LOCALAPPDATA%\Android\Sdk\build-tools
echo Adding: %BUILD_TOOLS%
powershell -Command "Add-MpPreference -ExclusionPath '%BUILD_TOOLS%'" 2>nul
if %errorLevel% equ 0 (echo ✓ Added successfully) else (echo ! Failed or already exists)

echo.
echo ========================================
echo Exclusions added successfully!
echo ========================================
echo.
echo Next steps:
echo 1. Close and reopen Android Studio
echo 2. Open your SafeNest project
echo 3. Let Gradle sync complete
echo 4. Enjoy much faster performance!
echo.
echo Note: If you moved your project to a different location,
echo       update PROJECT_PATH in this script and run again.
echo.
pause
