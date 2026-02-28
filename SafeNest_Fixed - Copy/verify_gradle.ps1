# SafeNest Gradle Sync Verification Script (PowerShell)
# Checks if your project is properly configured for Android Studio

Write-Host "======================================" -ForegroundColor Cyan
Write-Host "SafeNest - Gradle Sync Verification" -ForegroundColor Cyan
Write-Host "======================================" -ForegroundColor Cyan
Write-Host ""

# Check if we're in the right directory
if (-not (Test-Path "build.gradle.kts")) {
    Write-Host "❌ ERROR: Not in project root directory" -ForegroundColor Red
    Write-Host "Please run this script from the SafeNest_Fixed folder" -ForegroundColor Yellow
    pause
    exit 1
}

Write-Host "Checking project configuration..." -ForegroundColor White
Write-Host ""

# Check for local.properties
if (Test-Path "local.properties") {
    Write-Host "✓ local.properties found" -ForegroundColor Green
    
    # Check if SDK path is set
    $content = Get-Content "local.properties" -Raw
    if ($content -match "sdk\.dir") {
        Write-Host "✓ SDK path is configured" -ForegroundColor Green
        
        # Extract and display SDK path
        $sdkLine = $content -split "`n" | Where-Object { $_ -match "sdk\.dir" }
        Write-Host "  SDK Location: $sdkLine" -ForegroundColor Gray
    } else {
        Write-Host "❌ SDK path is NOT configured in local.properties" -ForegroundColor Red
        Write-Host "  Please add: sdk.dir=C:\\Users\\PRANAV\\AppData\\Local\\Android\\Sdk" -ForegroundColor Yellow
    }
} else {
    Write-Host "⚠ local.properties NOT found" -ForegroundColor Yellow
    Write-Host "  This file will be created automatically by Android Studio" -ForegroundColor Gray
}

# Check for gradle wrapper
if (Test-Path "gradlew.bat") {
    Write-Host "✓ Gradle wrapper found" -ForegroundColor Green
} else {
    Write-Host "❌ Gradle wrapper NOT found" -ForegroundColor Red
}

# Check for settings.gradle.kts
if (Test-Path "settings.gradle.kts") {
    Write-Host "✓ settings.gradle.kts found" -ForegroundColor Green
} else {
    Write-Host "❌ settings.gradle.kts NOT found" -ForegroundColor Red
}

# Check for app module
if ((Test-Path "app") -and (Test-Path "app/build.gradle.kts")) {
    Write-Host "✓ App module configured correctly" -ForegroundColor Green
} else {
    Write-Host "❌ App module NOT found or misconfigured" -ForegroundColor Red
}

# Check for google-services.json
if (Test-Path "app/google-services.json") {
    Write-Host "✓ google-services.json found" -ForegroundColor Green
} else {
    Write-Host "⚠ google-services.json NOT found" -ForegroundColor Yellow
    Write-Host "  You'll need to add this for Firebase functionality" -ForegroundColor Gray
    Write-Host "  See FIREBASE_SETUP.md for instructions" -ForegroundColor Gray
}

# Check Android Studio installation
Write-Host ""
Write-Host "Checking Android Studio installation..." -ForegroundColor White

$studioPaths = @(
    "$env:LOCALAPPDATA\Google\AndroidStudio*",
    "$env:ProgramFiles\Android\Android Studio",
    "C:\Program Files\Android\Android Studio"
)

$foundStudio = $false
foreach ($path in $studioPaths) {
    if (Test-Path $path) {
        Write-Host "✓ Android Studio installation found at: $path" -ForegroundColor Green
        $foundStudio = $true
        break
    }
}

if (-not $foundStudio) {
    Write-Host "⚠ Android Studio installation not found in common locations" -ForegroundColor Yellow
}

# Check if Android SDK exists
Write-Host ""
Write-Host "Checking Android SDK..." -ForegroundColor White

$sdkPath = "$env:LOCALAPPDATA\Android\Sdk"
if (Test-Path $sdkPath) {
    Write-Host "✓ Android SDK found at: $sdkPath" -ForegroundColor Green
    
    # Check for essential SDK components
    if (Test-Path "$sdkPath\platform-tools") {
        Write-Host "  ✓ Platform tools installed" -ForegroundColor Green
    }
    if (Test-Path "$sdkPath\build-tools") {
        Write-Host "  ✓ Build tools installed" -ForegroundColor Green
    }
    if (Test-Path "$sdkPath\platforms\android-34") {
        Write-Host "  ✓ Android API 34 platform installed" -ForegroundColor Green
    } else {
        Write-Host "  ⚠ Android API 34 platform NOT installed" -ForegroundColor Yellow
        Write-Host "    Install via SDK Manager in Android Studio" -ForegroundColor Gray
    }
} else {
    Write-Host "⚠ Android SDK not found at default location" -ForegroundColor Yellow
    Write-Host "  Expected: $sdkPath" -ForegroundColor Gray
}

# Check Windows Defender exclusions
Write-Host ""
Write-Host "Checking Windows Defender exclusions..." -ForegroundColor White

try {
    $exclusions = Get-MpPreference | Select-Object -ExpandProperty ExclusionPath
    
    $projectPath = (Get-Location).Path
    $isProjectExcluded = $exclusions -contains $projectPath
    
    $sdkExcluded = $exclusions -like "*Android\Sdk*"
    $gradleExcluded = $exclusions -like "*\.gradle*"
    
    if ($isProjectExcluded) {
        Write-Host "✓ Project folder is excluded from Defender" -ForegroundColor Green
    } else {
        Write-Host "❌ Project folder is NOT excluded from Defender" -ForegroundColor Red
        Write-Host "  This will cause SEVERE performance issues!" -ForegroundColor Red
        Write-Host "  Run ADD_DEFENDER_EXCLUSIONS.bat as Administrator" -ForegroundColor Yellow
    }
    
    if ($sdkExcluded) {
        Write-Host "✓ Android SDK is excluded from Defender" -ForegroundColor Green
    } else {
        Write-Host "❌ Android SDK is NOT excluded from Defender" -ForegroundColor Red
    }
    
    if ($gradleExcluded) {
        Write-Host "✓ Gradle cache is excluded from Defender" -ForegroundColor Green
    } else {
        Write-Host "❌ Gradle cache is NOT excluded from Defender" -ForegroundColor Red
    }
} catch {
    Write-Host "⚠ Could not check Defender exclusions (requires admin)" -ForegroundColor Yellow
}

Write-Host ""
Write-Host "======================================" -ForegroundColor Cyan
Write-Host "Attempting Gradle sync..." -ForegroundColor Cyan
Write-Host "======================================" -ForegroundColor Cyan
Write-Host ""

# Try to run gradle
if (Test-Path "gradlew.bat") {
    Write-Host "Running: gradlew.bat tasks" -ForegroundColor Gray
    Write-Host ""
    
    try {
        $output = & ".\gradlew.bat" tasks 2>&1 | Select-Object -First 30
        Write-Host $output
        
        if ($LASTEXITCODE -eq 0) {
            Write-Host ""
            Write-Host "✓✓✓ SUCCESS! Gradle is working correctly!" -ForegroundColor Green
            Write-Host ""
            Write-Host "Your project is ready to open in Android Studio!" -ForegroundColor Cyan
        } else {
            Write-Host ""
            Write-Host "❌ Gradle sync failed" -ForegroundColor Red
            Write-Host ""
            Write-Host "Common fixes:" -ForegroundColor Yellow
            Write-Host "1. Verify SDK path in local.properties" -ForegroundColor White
            Write-Host "2. Check your internet connection" -ForegroundColor White
            Write-Host "3. Run: gradlew.bat --stop" -ForegroundColor White
            Write-Host "4. Delete $env:USERPROFILE\.gradle\caches and try again" -ForegroundColor White
        }
    } catch {
        Write-Host "❌ Error running Gradle: $_" -ForegroundColor Red
    }
} else {
    Write-Host "⚠ Skipping Gradle test - wrapper not found" -ForegroundColor Yellow
}

Write-Host ""
Write-Host "======================================" -ForegroundColor Cyan
Write-Host "Verification Complete" -ForegroundColor Cyan
Write-Host "======================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "Next steps:" -ForegroundColor White
Write-Host "1. If there are RED ❌ marks above, fix those issues first" -ForegroundColor White
Write-Host "2. Run ADD_DEFENDER_EXCLUSIONS.bat as Administrator" -ForegroundColor White
Write-Host "3. Open the project in Android Studio" -ForegroundColor White
Write-Host "4. Wait for Gradle sync to complete" -ForegroundColor White
Write-Host ""

pause
