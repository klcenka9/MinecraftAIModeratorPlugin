package com.minecraftmoderator.utils;

import com.minecraftmoderator.MinecraftAIModerator;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

public class MuteManager {
    
    private final MinecraftAIModerator plugin;
    private final Logger logger;
    private final DatabaseManager databaseManager;
    
    // Map of muted players: UUID -> MuteInfo
    private final Map<UUID, MuteInfo> mutedPlayers;
    
    // Map of active mute tasks
    private final Map<UUID, BukkitTask> muteTasks;
    
    public MuteManager(MinecraftAIModerator plugin, DatabaseManager databaseManager) {
        this.plugin = plugin;
        this.logger = plugin.getPluginLogger();
        this.databaseManager = databaseManager;
        this.mutedPlayers = new ConcurrentHashMap<>();
        this.muteTasks = new ConcurrentHashMap<>();
    }
    
    /**
     * Mute a player for a specified duration
     * @param player The player to mute
     * @param durationMinutes Duration in minutes (0 = permanent)
     * @param reason Reason for mute
     * @param mutedBy Who issued the mute
     * @return true if muted successfully
     */
    public boolean mutePlayer(Player player, int durationMinutes, String reason, String mutedBy) {
        UUID playerUuid = player.getUniqueId();
        
        // Cancel existing mute if any
        unmutePlayer(playerUuid);
        
        long muteEndTime = durationMinutes > 0 ? 
            System.currentTimeMillis() + (durationMinutes * 60 * 1000L) : 0;
        
        MuteInfo muteInfo = new MuteInfo(playerUuid, player.getName(), muteEndTime, reason, mutedBy);
        mutedPlayers.put(playerUuid, muteInfo);
        
        // Log to database
        databaseManager.logMute(playerUuid, player.getName(), durationMinutes, reason, mutedBy);
        
        // Notify player
        if (durationMinutes > 0) {
            player.sendMessage(ChatColor.RED + "[AI Moderator] " + ChatColor.WHITE + 
                "You have been muted for " + durationMinutes + " minutes.");
        } else {
            player.sendMessage(ChatColor.RED + "[AI Moderator] " + ChatColor.WHITE + 
                "You have been permanently muted.");
        }
        player.sendMessage(ChatColor.GRAY + "Reason: " + reason);
        
        // Schedule unmute if temporary
        if (durationMinutes > 0) {
            BukkitTask task = new BukkitRunnable() {
                @Override
                public void run() {
                    unmutePlayer(playerUuid);
                }
            }.runTaskLater(plugin, durationMinutes * 60 * 20L); // Convert minutes to ticks
            
            muteTasks.put(playerUuid, task);
        }
        
        logger.info("Player " + player.getName() + " muted by " + mutedBy + 
            " for " + (durationMinutes > 0 ? durationMinutes + " minutes" : "permanent") + 
            ". Reason: " + reason);
        
        return true;
    }
    
    /**
     * Unmute a player
     * @param playerUuid UUID of player to unmute
     * @return true if unmuted successfully
     */
    public boolean unmutePlayer(UUID playerUuid) {
        MuteInfo muteInfo = mutedPlayers.remove(playerUuid);
        
        if (muteInfo == null) {
            return false;
        }
        
        // Cancel scheduled task
        BukkitTask task = muteTasks.remove(playerUuid);
        if (task != null) {
            task.cancel();
        }
        
        // Notify player if online
        Player player = Bukkit.getPlayer(playerUuid);
        if (player != null && player.isOnline()) {
            player.sendMessage(ChatColor.GREEN + "[AI Moderator] " + ChatColor.WHITE + 
                "You have been unmuted.");
        }
        
        logger.info("Player " + muteInfo.getPlayerName() + " unmuted");
        
        return true;
    }
    
    /**
     * Check if player is muted
     * @param playerUuid Player UUID
     * @return true if muted
     */
    public boolean isMuted(UUID playerUuid) {
        return mutedPlayers.containsKey(playerUuid);
    }
    
    /**
     * Get mute info for player
     * @param playerUuid Player UUID
     * @return MuteInfo or null
     */
    public MuteInfo getMuteInfo(UUID playerUuid) {
        return mutedPlayers.get(playerUuid);
    }
    
    /**
     * Check if player can chat (not muted)
     * @param playerUuid Player UUID
     * @return true if can chat
     */
    public boolean canChat(UUID playerUuid) {
        return !isMuted(playerUuid);
    }
    
    /**
     * Send mute reminder to player
     * @param player Player to notify
     */
    public void sendMuteReminder(Player player) {
        MuteInfo muteInfo = mutedPlayers.get(player.getUniqueId());
        if (muteInfo == null) return;
        
        long remaining = muteInfo.getRemainingTime();
        if (remaining > 0) {
            long minutes = remaining / 60000;
            long seconds = (remaining % 60000) / 1000;
            player.sendMessage(ChatColor.RED + "[AI Moderator] " + ChatColor.WHITE + 
                "You are muted! Remaining: " + minutes + "m " + seconds + "s");
        } else {
            player.sendMessage(ChatColor.RED + "[AI Moderator] " + ChatColor.WHITE + 
                "You are permanently muted!");
        }
        player.sendMessage(ChatColor.GRAY + "Reason: " + muteInfo.getReason());
    }
    
    /**
     * Get all muted players
     * @return Collection of mute info
     */
    public Collection<MuteInfo> getAllMutedPlayers() {
        return new ArrayList<>(mutedPlayers.values());
    }
    
    /**
     * Auto-mute player based on violation count
     * @param player The player
     * @param violationCount Number of recent violations
     * @return true if auto-muted
     */
    public boolean autoMute(Player player, int violationCount) {
        int threshold = plugin.getConfig().getInt("automute.threshold", 3);
        int duration = plugin.getConfig().getInt("automute.duration_minutes", 10);
        
        if (violationCount >= threshold) {
            mutePlayer(player, duration, 
                "Automatic mute: " + violationCount + " violations in short time", 
                "AutoModerator");
            return true;
        }
        return false;
    }
    
    /**
     * Clean up all mutes on plugin disable
     */
    public void cleanup() {
        for (BukkitTask task : muteTasks.values()) {
            task.cancel();
        }
        muteTasks.clear();
        mutedPlayers.clear();
    }
    
    /**
     * Mute information class
     */
    public static class MuteInfo {
        private final UUID playerUuid;
        private final String playerName;
        private final long muteEndTime; // 0 = permanent
        private final String reason;
        private final String mutedBy;
        private final long muteStartTime;
        
        public MuteInfo(UUID playerUuid, String playerName, long muteEndTime, 
                       String reason, String mutedBy) {
            this.playerUuid = playerUuid;
            this.playerName = playerName;
            this.muteEndTime = muteEndTime;
            this.reason = reason;
            this.mutedBy = mutedBy;
            this.muteStartTime = System.currentTimeMillis();
        }
        
        public UUID getPlayerUuid() { return playerUuid; }
        public String getPlayerName() { return playerName; }
        public long getMuteEndTime() { return muteEndTime; }
        public String getReason() { return reason; }
        public String getMutedBy() { return mutedBy; }
        public long getMuteStartTime() { return muteStartTime; }
        
        public boolean isPermanent() { return muteEndTime == 0; }
        
        public long getRemainingTime() {
            if (isPermanent()) return -1;
            return Math.max(0, muteEndTime - System.currentTimeMillis());
        }
        
        public String getFormattedDuration() {
            if (isPermanent()) return "Permanent";
            long remaining = getRemainingTime();
            long minutes = remaining / 60000;
            long seconds = (remaining % 60000) / 1000;
            return minutes + "m " + seconds + "s";
        }
    }
}
