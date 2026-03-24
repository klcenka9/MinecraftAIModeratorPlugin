package com.minecraftmoderator.moderation;

import com.minecraftmoderator.config.ConfigManager;
import com.minecraftmoderator.utils.DatabaseManager;
import com.minecraftmoderator.MinecraftAIModerator;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import java.util.List;
import java.util.ArrayList;

public class ModerationEngine {
    
    private final ConfigManager configManager;
    private final DatabaseManager databaseManager;
    
    // Compiled patterns for performance
    private Map<String, List<Pattern>> compiledPatterns;
    
    // Player message history for spam detection
    private Map<UUID, List<PlayerMessage>> playerMessageHistory;
    
    public ModerationEngine(ConfigManager configManager, DatabaseManager databaseManager) {
        this.configManager = configManager;
        this.databaseManager = databaseManager;
        this.playerMessageHistory = new HashMap<>();
        compilePatterns();
    }
    
    public void reloadRules() {
        compilePatterns();
    }
    
    private void compilePatterns() {
        compiledPatterns = new HashMap<>();
        
        // Compile profanity patterns
        List<String> profanityWords = new ArrayList<>(configManager.getProfanityWords());
        List<Pattern> profanityPatterns = new ArrayList<>();
        
        for (String word : profanityWords) {
            // Create case-insensitive word boundary pattern
            Pattern pattern = Pattern.compile("\\b" + Pattern.quote(word.toLowerCase()) + "\\b", Pattern.CASE_INSENSITIVE);
            profanityPatterns.add(pattern);
        }
        
        // Add regex patterns
        for (String regexPattern : configManager.getProfanityRegexPatterns()) {
            try {
                Pattern pattern = Pattern.compile(regexPattern, Pattern.CASE_INSENSITIVE);
                profanityPatterns.add(pattern);
            } catch (Exception e) {
                MinecraftAIModerator.getInstance().getPluginLogger()
                    .warning("Invalid regex pattern: " + regexPattern);
            }
        }
        
        compiledPatterns.put("profanity", profanityPatterns);
        
        // Compile inappropriate content patterns
        List<Pattern> contentPatterns = new ArrayList<>();
        for (String patternStr : configManager.getInappropriatePatterns()) {
            try {
                Pattern pattern = Pattern.compile(patternStr, Pattern.CASE_INSENSITIVE);
                contentPatterns.add(pattern);
            } catch (Exception e) {
                MinecraftAIModerator.getInstance().getPluginLogger()
                    .warning("Invalid content pattern: " + patternStr);
            }
        }
        compiledPatterns.put("inappropriate", contentPatterns);
        
        // Compile advertising patterns
        List<Pattern> advertisingPatterns = new ArrayList<>();
        for (String patternStr : configManager.getAdvertisingPatterns()) {
            try {
                Pattern pattern = Pattern.compile(patternStr, Pattern.CASE_INSENSITIVE);
                advertisingPatterns.add(pattern);
            } catch (Exception e) {
                MinecraftAIModerator.getInstance().getPluginLogger()
                    .warning("Invalid advertising pattern: " + patternStr);
            }
        }
        compiledPatterns.put("advertising", advertisingPatterns);
    }
    
    public Violation checkMessage(Player player, String message) {
        String playerName = player.getName();
        UUID playerUuid = player.getUniqueId();
        
        // Update message history
        updatePlayerMessageHistory(playerUuid, message);
        
        // Check profanity
        if (configManager.isProfanityFilterEnabled()) {
            Violation violation = checkProfanity(message);
            if (violation != null) return violation;
        }
        
        // Check spam
        if (configManager.isSpamDetectionEnabled()) {
            Violation violation = checkSpam(playerUuid, message);
            if (violation != null) return violation;
        }
        
        // Check inappropriate content
        if (configManager.isInappropriateFilterEnabled()) {
            Violation violation = checkInappropriateContent(message);
            if (violation != null) return violation;
        }
        
        // Check advertising
        if (configManager.isAdvertisingFilterEnabled()) {
            Violation violation = checkAdvertising(message);
            if (violation != null) return violation;
        }
        
        // Check caps spam
        if (configManager.isCapsSpamEnabled()) {
            Violation violation = checkCapsSpam(message);
            if (violation != null) return violation;
        }
        
        return null;
    }
    
    private Violation checkProfanity(String message) {
        if (!compiledPatterns.containsKey("profanity")) {
            return null;
        }
        
        String lowerMessage = message.toLowerCase();
        
        // Check whitelist first
        for (String whitelistWord : configManager.getWhitelistWords()) {
            if (lowerMessage.contains(whitelistWord.toLowerCase())) {
                return null;
            }
        }
        
        // Check patterns
        for (Pattern pattern : compiledPatterns.get("profanity")) {
            Matcher matcher = pattern.matcher(message);
            if (matcher.find()) {
                return new Violation(
                    ViolationType.PROFANITY,
                    "Inappropriate language detected",
                    configManager.getProfanitySeverity(),
                    matcher.group()
                );
            }
        }
        
        return null;
    }
    
    private Violation checkSpam(UUID playerUuid, String message) {
        List<PlayerMessage> playerMessages = playerMessageHistory.get(playerUuid);
        if (playerMessages == null) return null;
        
        long currentTime = System.currentTimeMillis();
        
        // Check message frequency
        int recentMessages = 0;
        for (PlayerMessage playerMessage : playerMessages) {
            if (currentTime - playerMessage.getTimestamp() <= 60000) { // Last minute
                recentMessages++;
            }
        }
        
        if (recentMessages > configManager.getMaxMessagesPerMinute()) {
            return new Violation(
                ViolationType.SPAM,
                "Too many messages in short time",
                configManager.getSpamSeverity(),
                null
            );
        }
        
        // Check repeated characters
        if (message.length() >= configManager.getMinMessageLength()) {
            for (char c : message.toCharArray()) {
                if (countRepeatedChars(message, c) > configManager.getMaxRepeatedChars()) {
                    return new Violation(
                        ViolationType.SPAM,
                        "Excessive repeated characters",
                        configManager.getSpamSeverity(),
                        String.valueOf(c)
                    );
                }
            }
        }
        
        // Check duplicate messages
        int duplicateCount = 0;
        for (PlayerMessage playerMessage : playerMessages) {
            if (currentTime - playerMessage.getTimestamp() <= 30000 && // Last 30 seconds
                playerMessage.getMessage().equalsIgnoreCase(message)) {
                duplicateCount++;
            }
        }
        
        if (duplicateCount > 2) {
            return new Violation(
                ViolationType.SPAM,
                "Repeating the same message",
                configManager.getSpamSeverity(),
                null
            );
        }
        
        return null;
    }
    
    private Violation checkInappropriateContent(String message) {
        if (!compiledPatterns.containsKey("inappropriate")) {
            return null;
        }
        
        for (Pattern pattern : compiledPatterns.get("inappropriate")) {
            Matcher matcher = pattern.matcher(message);
            if (matcher.find()) {
                return new Violation(
                    ViolationType.INAPPROPRIATE_CONTENT,
                    "Inappropriate content detected",
                    configManager.getInappropriateSeverity(),
                    matcher.group()
                );
            }
        }
        
        return null;
    }
    
    private Violation checkAdvertising(String message) {
        if (!compiledPatterns.containsKey("advertising")) {
            return null;
        }
        
        for (Pattern pattern : compiledPatterns.get("advertising")) {
            Matcher matcher = pattern.matcher(message);
            if (matcher.find()) {
                return new Violation(
                    ViolationType.ADVERTISING,
                    "Server advertising detected",
                    configManager.getAdvertisingSeverity(),
                    matcher.group()
                );
            }
        }
        
        return null;
    }
    
    private Violation checkCapsSpam(String message) {
        if (message.length() < configManager.getCapsMinLength()) {
            return null;
        }
        
        int capsCount = 0;
        for (char c : message.toCharArray()) {
            if (Character.isUpperCase(c)) {
                capsCount++;
            }
        }
        
        double capsPercentage = (double) capsCount / message.length() * 100;
        
        if (capsPercentage > configManager.getMaxCapsPercentage()) {
            return new Violation(
                ViolationType.CAPS_SPAM,
                "Excessive capitalization",
                configManager.getCapsSeverity(),
                String.format("%.1f%% caps", capsPercentage)
            );
        }
        
        return null;
    }
    
    private void updatePlayerMessageHistory(UUID playerUuid, String message) {
        List<PlayerMessage> messages = playerMessageHistory.computeIfAbsent(playerUuid, k -> new ArrayList<>());
        
        // Add new message
        messages.add(new PlayerMessage(message, System.currentTimeMillis()));
        
        // Remove old messages (keep last 100)
        if (messages.size() > 100) {
            messages.subList(0, messages.size() - 100).clear();
        }
        
        // Remove messages older than 5 minutes
        long currentTime = System.currentTimeMillis();
        messages.removeIf(msg -> currentTime - msg.getTimestamp() > 300000);
    }
    
    private int countRepeatedChars(String message, char c) {
        int maxCount = 0;
        int currentCount = 0;
        
        for (char messageChar : message.toCharArray()) {
            if (messageChar == c) {
                currentCount++;
                maxCount = Math.max(maxCount, currentCount);
            } else {
                currentCount = 0;
            }
        }
        
        return maxCount;
    }
    
    public void logViolation(String playerName, UUID playerUuid, String message, Violation violation) {
        databaseManager.logViolation(playerName, playerUuid, message, violation);
    }
    
    // Inner class for tracking player messages
    private static class PlayerMessage {
        private final String message;
        private final long timestamp;
        
        public PlayerMessage(String message, long timestamp) {
            this.message = message;
            this.timestamp = timestamp;
        }
        
        public String getMessage() { return message; }
        public long getTimestamp() { return timestamp; }
    }
}
