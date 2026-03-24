@echo off
echo Building Minecraft AI Moderator Plugin...
echo.

REM Check if Maven is installed
mvn --version >nul 2>&1
if %errorlevel% neq 0 (
    echo ERROR: Maven is not installed or not in PATH
    echo Please install Apache Maven and try again
    echo Download from: https://maven.apache.org/download.cgi
    pause
    exit /b 1
)

echo Maven found, starting build...
echo.

REM Clean and package
call mvn clean package

if %errorlevel% equ 0 (
    echo.
    echo ========================================
    echo BUILD SUCCESSFUL!
    echo ========================================
    echo.
    echo JAR file created: target\MinecraftAIModerator-1.0.0.jar
    echo.
    echo Installation:
    echo 1. Copy the JAR file to your server's plugins folder
    echo 2. Restart or reload your server
    echo 3. Configure the plugin in plugins\MinecraftAIModerator\config.yml
    echo.
    echo Commands:
    echo - /aimoderator reload - Reload configuration
    echo - /aimoderator stats - Show statistics
    echo - /whitelist add <player> - Add player to whitelist
    echo.
    
    REM Ask if user wants to open the target directory
    set /p openDir="Do you want to open the target directory? (y/n): "
    if /i "%openDir%"=="y" (
        start "" "target"
    )
) else (
    echo.
    echo ========================================
    echo BUILD FAILED!
    echo ========================================
    echo.
    echo Please check the error messages above
    pause
)

pause
