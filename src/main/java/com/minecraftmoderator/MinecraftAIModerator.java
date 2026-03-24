package com.minecraftmoderator;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.minecraftmoderator.commands.AIModeratorCommand;
import com.minecraftmoderator.commands.WhitelistCommand;
import com.minecraftmoderator.config.ConfigManager;
import com.minecraftmoderator.listeners.ChatListener;
import com.minecraftmoderator.moderation.ModerationEngine;
import com.minecraftmoderator.utils.DatabaseManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.logging.Logger;

public class MinecraftAIModerator extends JavaPlugin {
    
    private static MinecraftAIModerator instance;
    private Logger logger;
    
    private ConfigManager configManager;
    private ModerationEngine moderationEngine;
    private DatabaseManager databaseManager;
    private ChatListener chatListener;
    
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
        databaseManager = new DatabaseManager(databaseFile);
        
        logger.info("Database initialized.");
    }
    
    private void initializeModerationEngine() {
        logger.info("Initializing moderation engine...");
        
        moderationEngine = new ModerationEngine(configManager, databaseManager);
        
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
    
    public Gson getGson() {
        return gson;
    }
    
    public void reloadPluginConfig() {
        reloadConfig();
        configManager.reload();
        moderationEngine.reloadRules();
        
        logger.info("Plugin configuration reloaded.");
    }
    
    public Logger getPluginLogger() {
        return logger;
    }
}
