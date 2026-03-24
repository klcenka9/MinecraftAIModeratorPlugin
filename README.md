# Minecraft AI Moderator Plugin

A powerful Bukkit/Spigot plugin that provides AI-powered chat moderation for Minecraft servers with support for Czech and English languages.

## Features

- **🤖 AI-Powered Moderation**: Advanced filtering for profanity, spam, inappropriate content, and advertising
- **🌐 Multi-Language Support**: Built-in support for Czech and English profanity detection
- **⚡ Real-Time Processing**: Instant chat message filtering with configurable actions
- **📊 Statistics & Logging**: Comprehensive violation tracking and player statistics
- **🔧 Highly Configurable**: Easy-to-use configuration system with customizable rules
- **👥 Whitelist System**: Exempt trusted players from moderation
- **🎮 Admin Commands**: Full command suite for server administrators
- **💾 SQLite Database**: Lightweight and efficient data storage

## Quick Start

### Requirements

- Minecraft server running Bukkit, Spigot, or Paper (1.16+ recommended)
- Java 8 or higher

### Installation

1. **Download the Plugin**
   ```bash
   # Build from source (requires Maven)
   git clone <repository-url>
   cd MinecraftAIModeratorPlugin
   ./build.bat  # Windows
   # or
   mvn clean package  # Linux/Mac
   ```

2. **Install to Server**
   - Copy `target/MinecraftAIModerator-1.0.0.jar` to your server's `plugins/` folder
   - Restart or reload your server

3. **Configure**
   - Edit `plugins/MinecraftAIModerator/config.yml` to customize settings
   - Use `/aimoderator reload` to apply changes without restart

### Basic Usage

```bash
# Reload configuration
/aimoderator reload

# View overall statistics
/aimoderator stats

# View player statistics
/aimoderator stats PlayerName

# Test message moderation
/aimoderator test "this is a test message"

# Add player to whitelist
/whitelist add PlayerName "Trusted admin"

# Remove player from whitelist
/whitelist remove PlayerName

# List whitelisted players
/whitelist list
```

## Configuration

### Main Configuration (`config.yml`)

```yaml
# General settings
notify_staff: true

# Profanity filter
profanity:
  enabled: true
  severity: MEDIUM  # LOW, MEDIUM, HIGH
  words:
    - "fuck"
    - "kurva"
    # ... more words
  regex_patterns:
    - "\\bf[uu]ck\\b"
    # ... more patterns

# Spam detection
spam:
  enabled: true
  severity: LOW
  max_messages_per_minute: 5
  max_repeated_chars: 10
  min_message_length: 3

# ... other sections
```

### Severity Levels

- **LOW**: Warning message to player
- **MEDIUM**: Strong warning with threat of kick
- **HIGH**: Automatic kick from server

### Permissions

| Permission | Description | Default |
|------------|-------------|---------|
| `aimoderator.*` | All AI Moderator permissions | - |
| `aimoderator.admin` | Administrative access | OP |
| `aimoderator.whitelist` | Manage whitelist | OP |
| `aimoderator.exempt` | Exempt from moderation | false |
| `aimoderator.notify` | Receive notifications | OP |

## Features in Detail

### Moderation Types

1. **Profanity Filter**
   - Detects inappropriate language
   - Supports Czech and English
   - Custom word lists and regex patterns
   - Whitelist for false positives

2. **Spam Detection**
   - Message frequency monitoring
   - Repeated character detection
   - Duplicate message prevention
   - Configurable time windows

3. **Inappropriate Content**
   - Blocks harmful or adult content
   - Customizable regex patterns
   - High severity by default

4. **Advertising Filter**
   - Blocks server advertising
   - URL and IP detection
   - Social media mentions
   - Custom patterns

5. **Caps Spam Detection**
   - Excessive capitalization
   - Percentage-based detection
   - Minimum message length

### Database Features

- **SQLite Database**: Lightweight and portable
- **Violation Logging**: Complete history of all violations
- **Player Statistics**: Track player behavior over time
- **Time-based Analytics**: 24h and 7-day statistics
- **Data Persistence**: Survives server restarts

### Admin Tools

- **Real-time Statistics**: Monitor moderation activity
- **Player Lookup**: Detailed violation history
- **Configuration Hot-reload**: Apply changes without restart
- **Test Commands**: Verify rule effectiveness
- **Whitelist Management**: Exempt trusted players

## Development

### Building from Source

1. **Prerequisites**
   - Java 8+
   - Apache Maven 3.6+

2. **Clone and Build**
   ```bash
   git clone <repository-url>
   cd MinecraftAIModeratorPlugin
   mvn clean package
   ```

3. **Output**
   - JAR file: `target/MinecraftAIModerator-1.0.0.jar`

### Project Structure

```
src/main/java/com/minecraftmoderator/
├── MinecraftAIModerator.java     # Main plugin class
├── commands/
│   ├── AIModeratorCommand.java   # Main admin command
│   └── WhitelistCommand.java      # Whitelist management
├── config/
│   └── ConfigManager.java        # Configuration handling
├── listeners/
│   └── ChatListener.java          # Chat event handling
├── moderation/
│   ├── ModerationEngine.java     # Core moderation logic
│   └── Violation.java             # Violation data model
└── utils/
    └── DatabaseManager.java       # Database operations
```

## Troubleshooting

### Common Issues

1. **Plugin Not Loading**
   - Check server console for errors
   - Ensure compatible server version
   - Verify Java version

2. **No Moderation Actions**
   - Check if filters are enabled in config
   - Verify player permissions
   - Check whitelist status

3. **Database Errors**
   - Ensure write permissions in plugin folder
   - Check disk space
   - Review console logs

### Debug Commands

```bash
# Check plugin status
/aimoderator info

# Test specific message
/aimoderator test "test message here"

# Reload configuration
/aimoderator reload
```

## Performance

- **Lightweight**: Minimal impact on server performance
- **Async Processing**: Non-blocking chat handling
- **Efficient Database**: Optimized SQLite operations
- **Smart Caching**: Compiled regex patterns

## Security

- **Permission System**: Granular access control
- **Input Validation**: Safe command processing
- **SQL Injection Protection**: Parameterized queries
- **Rate Limiting**: Built-in spam protection

## Support

- **Issues**: Report bugs via GitHub Issues
- **Documentation**: Check this README and in-game help
- **Community**: Join our Discord server

## License

This plugin is released under the MIT License. See LICENSE file for details.

## Changelog

### v1.0.0
- Initial release
- Core moderation features
- Multi-language support
- SQLite database integration
- Admin commands and permissions
- Configuration system
