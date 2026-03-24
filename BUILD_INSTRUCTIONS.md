# Build Instructions for Minecraft AI Moderator Plugin

## Prerequisites

Before building the plugin, you need to install Apache Maven:

### Option 1: Install Maven (Recommended)

1. **Download Maven**: https://maven.apache.org/download.cgi
2. **Extract to a folder** (e.g., `C:\maven`)
3. **Add to PATH**:
   - Press `Win + R`, type `sysdm.cpl`
   - Go to "Advanced" → "Environment Variables"
   - Add `MAVEN_HOME` = `C:\maven`
   - Add `%MAVEN_HOME%\bin` to PATH
4. **Verify installation**: Open new CMD and run `mvn --version`

### Option 2: Use Maven Wrapper (No Installation Required)

1. Download Maven Wrapper files:
   - `mvnw.cmd` (Windows) or `mvnw` (Linux/Mac)
   - `.mvn/wrapper/maven-wrapper.jar`
   - `.mvn/wrapper/maven-wrapper.properties`

2. Use wrapper commands instead of `mvn`

## Building the Plugin

### Method 1: Using Build Script (Windows)

```batch
# Double-click build.bat or run from command line
build.bat
```

### Method 2: Manual Maven Build

```bash
# Navigate to project directory
cd C:\Users\klcen\Documents\MinecraftAIModeratorPlugin

# Clean and package
mvn clean package

# Or skip tests for faster build
mvn clean package -DskipTests
```

### Method 3: Using Maven Wrapper

```bash
# If you have the wrapper files
./mvnw clean package
```

## Expected Output

After successful build, you'll find:
- `target/MinecraftAIModerator-1.0.0.jar` - The plugin file
- `target/classes/` - Compiled class files

## Installation

1. **Copy to Server**: Move the JAR file to your server's `plugins/` folder
2. **Restart Server**: Restart or reload your Minecraft server
3. **Configure**: Edit `plugins/MinecraftAIModerator/config.yml`

## Troubleshooting

### Maven Not Found
- Install Maven following Option 1 above
- Or use Maven wrapper (Option 2)

### Build Errors
- Check Java version: `java -version` (need Java 8+)
- Check Maven version: `mvn --version`
- Ensure you're in the correct directory

### Permission Errors
- Run Command Prompt as Administrator
- Check folder permissions

## Quick Test

After installation, test with:
```
/aimoderator info
/aimoderator test "hello world"
```

## Alternative: Pre-built JAR

If you don't want to build from source, you can:
1. Use the pre-built JAR (if available)
2. Request a pre-built version from the developer
3. Use an online Java compiler

## Development Setup

For development:
1. Install an IDE (IntelliJ IDEA recommended)
2. Import as Maven project
3. Add Spigot API dependency
4. Run/debug from IDE
