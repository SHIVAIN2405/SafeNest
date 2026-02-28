#!/bin/bash
# Gradle Sync Verification Script
# This script checks if your project is properly configured

echo "======================================"
echo "SafeNest - Gradle Sync Verification"
echo "======================================"
echo ""

# Color codes
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Check if we're in the right directory
if [ ! -f "build.gradle.kts" ]; then
    echo -e "${RED}❌ ERROR: Not in project root directory${NC}"
    echo "Please run this script from the SafeNest_Fixed folder"
    exit 1
fi

echo "Checking project configuration..."
echo ""

# Check for local.properties
if [ -f "local.properties" ]; then
    echo -e "${GREEN}✓${NC} local.properties found"
    # Check if SDK path is set
    if grep -q "sdk.dir" local.properties; then
        echo -e "${GREEN}✓${NC} SDK path is configured"
    else
        echo -e "${RED}❌${NC} SDK path is NOT configured in local.properties"
        echo "   Please add: sdk.dir=/path/to/your/android/sdk"
    fi
else
    echo -e "${YELLOW}⚠${NC} local.properties NOT found"
    echo "   This file will be created automatically by Android Studio"
fi

# Check for gradle wrapper
if [ -f "gradlew" ]; then
    echo -e "${GREEN}✓${NC} Gradle wrapper found"
    chmod +x gradlew
else
    echo -e "${RED}❌${NC} Gradle wrapper NOT found"
fi

# Check for settings.gradle.kts
if [ -f "settings.gradle.kts" ]; then
    echo -e "${GREEN}✓${NC} settings.gradle.kts found"
else
    echo -e "${RED}❌${NC} settings.gradle.kts NOT found"
fi

# Check for app module
if [ -d "app" ] && [ -f "app/build.gradle.kts" ]; then
    echo -e "${GREEN}✓${NC} App module configured correctly"
else
    echo -e "${RED}❌${NC} App module NOT found or misconfigured"
fi

# Check for google-services.json
if [ -f "app/google-services.json" ]; then
    echo -e "${GREEN}✓${NC} google-services.json found"
else
    echo -e "${YELLOW}⚠${NC} google-services.json NOT found"
    echo "   You'll need to add this for Firebase functionality"
    echo "   See FIREBASE_SETUP.md for instructions"
fi

echo ""
echo "======================================"
echo "Attempting Gradle sync..."
echo "======================================"
echo ""

# Try to run gradle tasks
if [ -f "gradlew" ]; then
    echo "Running: ./gradlew tasks"
    ./gradlew tasks --console=plain 2>&1 | head -20
    
    if [ ${PIPESTATUS[0]} -eq 0 ]; then
        echo ""
        echo -e "${GREEN}✓✓✓ SUCCESS! Gradle is working correctly!${NC}"
        echo ""
        echo "Your project is ready to open in Android Studio!"
    else
        echo ""
        echo -e "${RED}❌ Gradle sync failed${NC}"
        echo ""
        echo "Common fixes:"
        echo "1. Verify SDK path in local.properties"
        echo "2. Check your internet connection"
        echo "3. Run: ./gradlew --stop"
        echo "4. Delete ~/.gradle/caches and try again"
    fi
else
    echo -e "${YELLOW}Skipping Gradle test - wrapper not found${NC}"
fi

echo ""
echo "======================================"
echo "Verification Complete"
echo "======================================"
