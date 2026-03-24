package com.minecraftmoderator;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.minecraftmoderator.commands.AIModeratorCommand;
import com.minecraftmoderator.commands.MuteCommand;
import com.minecraftmoderator.commands.WhitelistCommand;
import com.minecraftmoderator.config.ConfigManager;
import com.minecraftmoderator.listeners.ChatListener;
import com.minecraftmoderator.moderation.ModerationEngine;
import com.minecraftmoderator.utils.DatabaseManager;
import com.minecraftmoderator.utils.DiscordWebhookManager;
import com.minecraftmoderator.utils.MuteManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.SQLException;
import java.util.logging.Logger;

public class MinecraftAIModerator extends JavaPlugin {
    
    private static MinecraftAIModerator instance;
    private Logger logger;
    
    private ConfigManager configManager;
    private ModerationEngine moderationEngine;
    private DatabaseManager databaseManager;
    private ChatListener chatListener;
    private MuteManager muteManager;
    private DiscordWebhookManager discordWebhookManager;
    
    private Gson gson;
    
    @Override
    public void onEnable() {
        instance = this;
        logger = getLogger();
        
        // Initialize Gson
        gson = new GsonBuilder().setPrettyPrinting().create();
        
        logger.info("Starting Minecraft AI Moderator...");
        
        try {
            // Initialize configuration
            initializeConfig();
            
            // Initialize database
            initializeDatabase();
            
            // Initialize moderation engine
            initializeModerationEngine();
            
            // Register events
            registerEvents();
            
            // Register commands
            registerCommands();
            
            logger.info("Minecraft AI Moderator enabled successfully!");
            
        } catch (Exception e) {
            logger.severe("Failed to enable Minecraft AI Moderator: " + e.getMessage());
            e.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
        }
    }
    
    @Override
    public void onDisable() {
        logger.info("Disabling Minecraft AI Moderator...");
        
        if (muteManager != null) {
            muteManager.cleanup();
        }
        
        if (databaseManager != null) {
            databaseManager.close();
        }
        
        logger.info("Minecraft AI Moderator disabled.");
    }
    
    private void initializeConfig() {
        logger.info("Initializing configuration...");
        
        // Save default config
        saveDefaultConfig();
        
        // Initialize config manager
        configManager = new ConfigManager(this);
        
        // Create plugin data folder
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }
        
        logger.info("Configuration initialized.");
    }
    
    private void initializeDatabase() {
        logger.info("Initializing database...");
        
        File databaseFile = new File(getDataFolder(), "moderation.db");
        try {
            databaseManager = new DatabaseManager(databaseFile);
        } catch (SQLException e) {
            logger.severe("Failed to initialize database: " + e.getMessage());
            e.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
        }
        
        logger.info("Database initialized.");
    }
    
    private void initializeModerationEngine() {
        logger.info("Initializing moderation engine...");
        
        moderationEngine = new ModerationEngine(configManager, databaseManager);
        muteManager = new MuteManager(this, databaseManager);
        discordWebhookManager = new DiscordWebhookManager(this);
        
        logger.info("Moderation engine initialized.");
    }
    
    private void registerEvents() {
        logger.info("Registering events...");
        
        chatListener = new ChatListener(moderationEngine, configManager);
        getServer().getPluginManager().registerEvents(chatListener, this);
        
        logger.info("Events registered.");
    }
    
    private void registerCommands() {
        logger.info("Registering commands...");
        
        // Main command
        getCommand("aimoderator").setExecutor(new AIModeratorCommand(this));
        
        // Whitelist command
        getCommand("whitelist").setExecutor(new WhitelistCommand(this));
        
        // Mute command
        getCommand("mute").setExecutor(new MuteCommand(this));
        
        logger.info("Commands registered.");
    }
    
    // Getters
    public static MinecraftAIModerator getInstance() {
        return instance;
    }
    
    public ConfigManager getConfigManager() {
        return configManager;
    }
    
    public ModerationEngine getModerationEngine() {
        return moderationEngine;
    }
    
    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }
    
    public MuteManager getMuteManager() {
        return muteManager;
    }
    
    public DiscordWebhookManager getDiscordWebhookManager() {
        return discordWebhookManager;
    }
    
    public Gson getGson() {
        return gson;
    }
    
    public void reloadPluginConfig() {
        reloadConfig();
        configManager.reload();
        moderationEngine.reloadRules();
        discordWebhookManager.reload();
        
        logger.info("Plugin configuration reloaded.");
    }
    
    public Logger getPluginLogger() {
        return logger;
    }
}
