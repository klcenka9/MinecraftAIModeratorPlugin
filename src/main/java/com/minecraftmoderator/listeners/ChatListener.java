package com.minecraftmoderator.listeners;

import com.minecraftmoderator.config.ConfigManager;
import com.minecraftmoderator.moderation.ModerationEngine;
import com.minecraftmoderator.moderation.Violation;
import com.minecraftmoderator.MinecraftAIModerator;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.UUID;

public class ChatListener implements Listener {
    
    private final ModerationEngine moderationEngine;
    private final ConfigManager configManager;
    
    public ChatListener(ModerationEngine moderationEngine, ConfigManager configManager) {
        this.moderationEngine = moderationEngine;
        this.configManager = configManager;
    }
    
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        String message = event.getMessage();
        UUID playerUuid = player.getUniqueId();
        
        // Check if player is exempt from moderation
        if (isExempt(player)) {
            return;
        }
        
        // Check message for violations
        Violation violation = moderationEngine.checkMessage(player, message);
        
        if (violation != null) {
            // Handle the violation
            handleViolation(player, message, violation);
            
            // Cancel the chat event
            event.setCancelled(true);
        }
    }
    
    private boolean isExempt(Player player) {
        // Check permission
        if (player.hasPermission("aimoderator.exempt")) {
            return true;
        }
        
        // Check whitelist
        return configManager.isWhitelisted(player.getUniqueId());
    }
    
    private void handleViolation(Player player, String originalMessage, Violation violation) {
        String playerName = player.getName();
        
        // Log the violation
        moderationEngine.logViolation(playerName, player.getUniqueId(), originalMessage, violation);
        
        // Notify staff (if enabled)
        if (configManager.isNotifyStaffEnabled()) {
            notifyStaff(playerName, violation);
        }
        
        // Take action based on severity
        switch (violation.getSeverity()) {
            case LOW:
                handleLowSeverity(player, violation);
                break;
            case MEDIUM:
                handleMediumSeverity(player, violation);
                break;
            case HIGH:
                handleHighSeverity(player, violation);
                break;
        }
    }
    
    private void handleLowSeverity(Player player, Violation violation) {
        // Send warning message
        player.sendMessage(ChatColor.YELLOW + "[AI Moderator] " + ChatColor.WHITE + 
                          "Please watch your language. " + violation.getReason());
        
        // Log action
        MinecraftAIModerator.getInstance().getPluginLogger()
            .info("Low severity warning sent to " + player.getName() + ": " + violation.getReason());
    }
    
    private void handleMediumSeverity(Player player, Violation violation) {
        // Send stronger warning
        player.sendMessage(ChatColor.RED + "[AI Moderator] " + ChatColor.WHITE + 
                          "Warning: " + violation.getReason());
        player.sendMessage(ChatColor.RED + "Repeated violations may result in a kick.");
        
        // Log action
        MinecraftAIModerator.getInstance().getPluginLogger()
            .warning("Medium severity warning sent to " + player.getName() + ": " + violation.getReason());
    }
    
    private void handleHighSeverity(Player player, Violation violation) {
        // Kick player
        String kickReason = ChatColor.RED + "Kicked by AI Moderator\n" + 
                           ChatColor.WHITE + "Reason: " + violation.getReason() + "\n" +
                           ChatColor.GRAY + "You can rejoin, but please follow the rules.";
        
        player.kickPlayer(kickReason);
        
        // Log action
        MinecraftAIModerator.getInstance().getPluginLogger()
            .severe("High severity - kicked " + player.getName() + ": " + violation.getReason());
    }
    
    private void notifyStaff(String playerName, Violation violation) {
        String notification = ChatColor.RED + "[AI Moderator] " + 
                             ChatColor.WHITE + playerName + " violated rules: " + 
                             ChatColor.YELLOW + violation.getReason() + 
                             ChatColor.GRAY + " (" + violation.getSeverity().toString().toLowerCase() + ")";
        
        // Send to all players with notify permission
        for (Player staff : MinecraftAIModerator.getInstance().getServer().getOnlinePlayers()) {
            if (staff.hasPermission("aimoderator.notify")) {
                staff.sendMessage(notification);
            }
        }
        
        // Log to console
        MinecraftAIModerator.getInstance().getPluginLogger()
            .info("Staff notification: " + playerName + " - " + violation.getReason());
    }
}
