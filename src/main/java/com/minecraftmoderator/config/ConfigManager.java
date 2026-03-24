package com.minecraftmoderator.config;

import com.minecraftmoderator.MinecraftAIModerator;
import com.minecraftmoderator.moderation.Severity;
import com.minecraftmoderator.moderation.Violation;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.*;
import java.util.logging.Logger;

public class ConfigManager {
    
    private final MinecraftAIModerator plugin;
    private final Logger logger;
    
    // Configuration cache
    private Set<String> profanityWords;
    private List<String> profanityRegexPatterns;
    private List<String> inappropriatePatterns;
    private List<String> advertisingPatterns;
    private Set<String> whitelistWords;
    private Set<UUID> whitelistedPlayers;
    
    // Settings
    private boolean profanityFilterEnabled;
    private boolean spamDetectionEnabled;
    private boolean inappropriateFilterEnabled;
    private boolean advertisingFilterEnabled;
    private boolean capsSpamEnabled;
    private boolean notifyStaffEnabled;
    
    // Severity settings
    private Severity profanitySeverity;
    private Severity spamSeverity;
    private Severity inappropriateSeverity;
    private Severity advertisingSeverity;
    private Severity capsSeverity;
    
    // Spam settings
    private int maxMessagesPerMinute;
    private int maxRepeatedChars;
    private int minMessageLength;
    
    // Caps settings
    private double maxCapsPercentage;
    private int capsMinLength;
    
    public ConfigManager(MinecraftAIModerator plugin) {
        this.plugin = plugin;
        this.logger = plugin.getPluginLogger();
        this.whitelistedPlayers = new HashSet<>();
        
        loadConfiguration();
        loadWhitelist();
    }
    
    public void reload() {
        loadConfiguration();
        loadWhitelist();
    }
    
    private void loadConfiguration() {
        FileConfiguration config = plugin.getConfig();
        
        // Load profanity settings
        ConfigurationSection profanitySection = config.getConfigurationSection("profanity");
        if (profanitySection != null) {
            profanityFilterEnabled = profanitySection.getBoolean("enabled", true);
            profanitySeverity = Severity.valueOf(profanitySection.getString("severity", "MEDIUM").toUpperCase());
            
            profanityWords = new HashSet<>(profanitySection.getStringList("words"));
            profanityRegexPatterns = profanitySection.getStringList("regex_patterns");
        } else {
            // Default values
            profanityFilterEnabled = true;
            profanitySeverity = Severity.MEDIUM;
            profanityWords = getDefaultProfanityWords();
            profanityRegexPatterns = new ArrayList<>();
        }
        
        // Load spam settings
        ConfigurationSection spamSection = config.getConfigurationSection("spam");
        if (spamSection != null) {
            spamDetectionEnabled = spamSection.getBoolean("enabled", true);
            spamSeverity = Severity.valueOf(spamSection.getString("severity", "LOW").toUpperCase());
            maxMessagesPerMinute = spamSection.getInt("max_messages_per_minute", 5);
            maxRepeatedChars = spamSection.getInt("max_repeated_chars", 10);
            minMessageLength = spamSection.getInt("min_message_length", 3);
        } else {
            spamDetectionEnabled = true;
            spamSeverity = Severity.LOW;
            maxMessagesPerMinute = 5;
            maxRepeatedChars = 10;
            minMessageLength = 3;
        }
        
        // Load inappropriate content settings
        ConfigurationSection inappropriateSection = config.getConfigurationSection("inappropriate_content");
        if (inappropriateSection != null) {
            inappropriateFilterEnabled = inappropriateSection.getBoolean("enabled", true);
            inappropriateSeverity = Severity.valueOf(inappropriateSection.getString("severity", "HIGH").toUpperCase());
            inappropriatePatterns = inappropriateSection.getStringList("patterns");
        } else {
            inappropriateFilterEnabled = true;
            inappropriateSeverity = Severity.HIGH;
            inappropriatePatterns = getDefaultInappropriatePatterns();
        }
        
        // Load advertising settings
        ConfigurationSection advertisingSection = config.getConfigurationSection("advertising");
        if (advertisingSection != null) {
            advertisingFilterEnabled = advertisingSection.getBoolean("enabled", true);
            advertisingSeverity = Severity.valueOf(advertisingSection.getString("severity", "MEDIUM").toUpperCase());
            advertisingPatterns = advertisingSection.getStringList("patterns");
        } else {
            advertisingFilterEnabled = true;
            advertisingSeverity = Severity.MEDIUM;
            advertisingPatterns = getDefaultAdvertisingPatterns();
        }
        
        // Load caps spam settings
        ConfigurationSection capsSection = config.getConfigurationSection("caps_spam");
        if (capsSection != null) {
            capsSpamEnabled = capsSection.getBoolean("enabled", true);
            capsSeverity = Severity.valueOf(capsSection.getString("severity", "LOW").toUpperCase());
            maxCapsPercentage = capsSection.getDouble("max_caps_percentage", 70.0);
            capsMinLength = capsSection.getInt("min_message_length", 5);
        } else {
            capsSpamEnabled = true;
            capsSeverity = Severity.LOW;
            maxCapsPercentage = 70.0;
            capsMinLength = 5;
        }
        
        // Load whitelist words
        ConfigurationSection whitelistSection = config.getConfigurationSection("whitelist");
        if (whitelistSection != null) {
            whitelistWords = new HashSet<>(whitelistSection.getStringList("words"));
        } else {
            whitelistWords = getDefaultWhitelistWords();
        }
        
        // Load general settings
        notifyStaffEnabled = config.getBoolean("notify_staff", true);
        
        logger.info("Configuration loaded successfully.");
    }
    
    private void loadWhitelist() {
        File whitelistFile = new File(plugin.getDataFolder(), "whitelist.yml");
        
        if (!whitelistFile.exists()) {
            // Create default whitelist file
            YamlConfiguration whitelistConfig = new YamlConfiguration();
            whitelistConfig.set("players", new ArrayList<>());
            try {
                whitelistConfig.save(whitelistFile);
            } catch (Exception e) {
                logger.warning("Failed to create whitelist file: " + e.getMessage());
            }
            return;
        }
        
        try {
            YamlConfiguration whitelistConfig = YamlConfiguration.loadConfiguration(whitelistFile);
            List<String> playerUuids = whitelistConfig.getStringList("players");
            
            whitelistedPlayers.clear();
            for (String uuidString : playerUuids) {
                try {
                    UUID uuid = UUID.fromString(uuidString);
                    whitelistedPlayers.add(uuid);
                } catch (IllegalArgumentException e) {
                    logger.warning("Invalid UUID in whitelist: " + uuidString);
                }
            }
            
            logger.info("Loaded " + whitelistedPlayers.size() + " whitelisted players.");
            
        } catch (Exception e) {
            logger.warning("Failed to load whitelist: " + e.getMessage());
        }
    }
    
    public void addToWhitelist(UUID playerUuid) {
        whitelistedPlayers.add(playerUuid);
        saveWhitelist();
    }
    
    public void removeFromWhitelist(UUID playerUuid) {
        whitelistedPlayers.remove(playerUuid);
        saveWhitelist();
    }
    
    public boolean isWhitelisted(UUID playerUuid) {
        return whitelistedPlayers.contains(playerUuid);
    }
    
    private void saveWhitelist() {
        File whitelistFile = new File(plugin.getDataFolder(), "whitelist.yml");
        YamlConfiguration whitelistConfig = new YamlConfiguration();
        
        List<String> playerUuids = new ArrayList<>();
        for (UUID uuid : whitelistedPlayers) {
            playerUuids.add(uuid.toString());
        }
        
        whitelistConfig.set("players", playerUuids);
        
        try {
            whitelistConfig.save(whitelistFile);
        } catch (Exception e) {
            logger.warning("Failed to save whitelist: " + e.getMessage());
        }
    }
    
    // Default values
    private Set<String> getDefaultProfanityWords() {
        Set<String> words = new HashSet<>();
        words.addAll(Arrays.asList(
            "fuck", "shit", "asshole", "bitch", "damn", "hell",
            "kurva", "pico", "sracka", "kokot", "do pice", "jebat",
            "curak", "pica"
        ));
        return words;
    }
    
    private List<String> getDefaultInappropriatePatterns() {
        return Arrays.asList(
            ".*nude.*",
            ".*porn.*",
            ".*sex.*",
            ".*drug.*",
            ".*kill.*yourself.*",
            ".*suicide.*"
        );
    }
    
    private List<String> getDefaultAdvertisingPatterns() {
        return Arrays.asList(
            ".*\\.com.*",
            ".*\\.net.*",
            ".*\\.org.*",
            ".*server.*ip.*",
            ".*join.*my.*server.*",
            ".*discord.*",
            ".*ts.*",
            ".*teamspeak.*"
        );
    }
    
    private Set<String> getDefaultWhitelistWords() {
        return new HashSet<>(Arrays.asList("ass", "hell", "damn"));
    }
    
    // Getters
    public Set<String> getProfanityWords() { return new HashSet<>(profanityWords); }
    public List<String> getProfanityRegexPatterns() { return new ArrayList<>(profanityRegexPatterns); }
    public List<String> getInappropriatePatterns() { return new ArrayList<>(inappropriatePatterns); }
    public List<String> getAdvertisingPatterns() { return new ArrayList<>(advertisingPatterns); }
    public Set<String> getWhitelistWords() { return new HashSet<>(whitelistWords); }
    
    public boolean isProfanityFilterEnabled() { return profanityFilterEnabled; }
    public boolean isSpamDetectionEnabled() { return spamDetectionEnabled; }
    public boolean isInappropriateFilterEnabled() { return inappropriateFilterEnabled; }
    public boolean isAdvertisingFilterEnabled() { return advertisingFilterEnabled; }
    public boolean isCapsSpamEnabled() { return capsSpamEnabled; }
    public boolean isNotifyStaffEnabled() { return notifyStaffEnabled; }
    
    public Severity getProfanitySeverity() { return profanitySeverity; }
    public Severity getSpamSeverity() { return spamSeverity; }
    public Severity getInappropriateSeverity() { return inappropriateSeverity; }
    public Severity getAdvertisingSeverity() { return advertisingSeverity; }
    public Severity getCapsSeverity() { return capsSeverity; }
    
    public int getMaxMessagesPerMinute() { return maxMessagesPerMinute; }
    public int getMaxRepeatedChars() { return maxRepeatedChars; }
    public int getMinMessageLength() { return minMessageLength; }
    
    public double getMaxCapsPercentage() { return maxCapsPercentage; }
    public int getCapsMinLength() { return capsMinLength; }
}
