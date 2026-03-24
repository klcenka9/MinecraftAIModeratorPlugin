package com.minecraftmoderator.utils;

import com.google.gson.Gson;
import com.minecraftmoderator.MinecraftAIModerator;
import com.minecraftmoderator.moderation.Violation;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

public class DiscordWebhookManager {
    
    private final Logger logger;
    private final MinecraftAIModerator plugin;
    private final Gson gson;
    
    private String webhookUrl;
    private boolean enabled;
    private String username;
    private String avatarUrl;
    private String serverName;
    
    public DiscordWebhookManager(MinecraftAIModerator plugin) {
        this.plugin = plugin;
        this.logger = plugin.getPluginLogger();
        this.gson = plugin.getGson();
        loadConfig();
    }
    
    private void loadConfig() {
        webhookUrl = plugin.getConfig().getString("discord.webhook_url", "");
        enabled = plugin.getConfig().getBoolean("discord.enabled", false);
        username = plugin.getConfig().getString("discord.username", "AI Moderator");
        avatarUrl = plugin.getConfig().getString("discord.avatar_url", "");
        serverName = plugin.getConfig().getString("discord.server_name", "Minecraft Server");
        
        if (enabled && webhookUrl.isEmpty()) {
            logger.warning("Discord webhook is enabled but no URL is configured!");
            enabled = false;
        }
    }
    
    public void reload() {
        loadConfig();
    }
    
    /**
     * Send violation notification to Discord
     */
    public CompletableFuture<Boolean> sendViolationNotification(Player player, Violation violation) {
        if (!enabled || webhookUrl.isEmpty()) {
            return CompletableFuture.completedFuture(false);
        }
        
        return CompletableFuture.supplyAsync(() -> {
            try {
                Map<String, Object> embed = createViolationEmbed(player, violation);
                Map<String, Object> payload = createWebhookPayload(embed);
                
                return sendWebhook(payload);
            } catch (Exception e) {
                logger.warning("Failed to send Discord notification: " + e.getMessage());
                return false;
            }
        });
    }
    
    /**
     * Send mute notification to Discord
     */
    public CompletableFuture<Boolean> sendMuteNotification(String playerName, String mutedBy, String reason, int durationMinutes) {
        if (!enabled || webhookUrl.isEmpty()) {
            return CompletableFuture.completedFuture(false);
        }
        
        return CompletableFuture.supplyAsync(() -> {
            try {
                Map<String, Object> embed = createMuteEmbed(playerName, mutedBy, reason, durationMinutes);
                Map<String, Object> payload = createWebhookPayload(embed);
                
                return sendWebhook(payload);
            } catch (Exception e) {
                logger.warning("Failed to send Discord mute notification: " + e.getMessage());
                return false;
            }
        });
    }
    
    /**
     * Send unmute notification to Discord
     */
    public CompletableFuture<Boolean> sendUnmuteNotification(String playerName, String unmutedBy) {
        if (!enabled || webhookUrl.isEmpty()) {
            return CompletableFuture.completedFuture(false);
        }
        
        return CompletableFuture.supplyAsync(() -> {
            try {
                Map<String, Object> embed = createUnmuteEmbed(playerName, unmutedBy);
                Map<String, Object> payload = createWebhookPayload(embed);
                
                return sendWebhook(payload);
            } catch (Exception e) {
                logger.warning("Failed to send Discord unmute notification: " + e.getMessage());
                return false;
            }
        });
    }
    
    /**
     * Create violation embed
     */
    private Map<String, Object> createViolationEmbed(Player player, Violation violation) {
        Map<String, Object> embed = new HashMap<>();
        embed.put("title", "🚨 Chat Violation Detected");
        embed.put("color", getColorForSeverity(violation.getSeverity()));
        embed.put("timestamp", System.currentTimeMillis());
        
        List<Map<String, Object>> fields = new ArrayList<>();
        
        fields.add(createField("Player", player.getName(), true));
        fields.add(createField("Type", violation.getType().toString(), true));
        fields.add(createField("Reason", violation.getReason(), true));
        fields.add(createField("Severity", violation.getSeverity().toString(), true));
        
        if (violation.getMatchedText() != null && !violation.getMatchedText().isEmpty()) {
            fields.add(createField("Matched Text", "`" + violation.getMatchedText() + "`", false));
        }
        
        embed.put("fields", fields);
        
        // Footer
        Map<String, Object> footer = new HashMap<>();
        footer.put("text", serverName + " • AI Moderator");
        embed.put("footer", footer);
        
        return embed;
    }
    
    /**
     * Create mute embed
     */
    private Map<String, Object> createMuteEmbed(String playerName, String mutedBy, String reason, int durationMinutes) {
        Map<String, Object> embed = new HashMap<>();
        embed.put("title", "🔇 Player Muted");
        embed.put("color", 15158332); // Orange
        
        List<Map<String, Object>> fields = new ArrayList<>();
        
        fields.add(createField("Player", playerName, true));
        fields.add(createField("Muted By", mutedBy, true));
        fields.add(createField("Reason", reason, true));
        fields.add(createField("Duration", durationMinutes > 0 ? durationMinutes + " minutes" : "Permanent", true));
        
        embed.put("fields", fields);
        
        Map<String, Object> footer = new HashMap<>();
        footer.put("text", serverName + " • AI Moderator");
        embed.put("footer", footer);
        
        return embed;
    }
    
    /**
     * Create unmute embed
     */
    private Map<String, Object> createUnmuteEmbed(String playerName, String unmutedBy) {
        Map<String, Object> embed = new HashMap<>();
        embed.put("title", "🔊 Player Unmuted");
        embed.put("color", 3066993); // Green
        
        List<Map<String, Object>> fields = new ArrayList<>();
        
        fields.add(createField("Player", playerName, true));
        fields.add(createField("Unmuted By", unmutedBy, true));
        
        embed.put("fields", fields);
        
        Map<String, Object> footer = new HashMap<>();
        footer.put("text", serverName + " • AI Moderator");
        embed.put("footer", footer);
        
        return embed;
    }
    
    /**
     * Create webhook payload
     */
    private Map<String, Object> createWebhookPayload(Map<String, Object> embed) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("username", username);
        payload.put("avatar_url", avatarUrl);
        payload.put("embeds", Arrays.asList(embed));
        
        return payload;
    }
    
    /**
     * Create embed field
     */
    private Map<String, Object> createField(String name, String value, boolean inline) {
        Map<String, Object> field = new HashMap<>();
        field.put("name", name);
        field.put("value", value);
        field.put("inline", inline);
        return field;
    }
    
    /**
     * Get color for severity level
     */
    private int getColorForSeverity(com.minecraftmoderator.moderation.Severity severity) {
        switch (severity) {
            case LOW:
                return 16776960; // Yellow
            case MEDIUM:
                return 16711680; // Orange
            case HIGH:
                return 16711680; // Red
            default:
                return 8421504; // Gray
        }
    }
    
    /**
     * Send webhook request
     */
    private boolean sendWebhook(Map<String, Object> payload) {
        try {
            URL url = new URL(webhookUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("User-Agent", "Minecraft-AI-Moderator/1.0");
            connection.setDoOutput(true);
            
            String jsonPayload = gson.toJson(payload);
            byte[] payloadBytes = jsonPayload.getBytes(StandardCharsets.UTF_8);
            
            try (OutputStream os = connection.getOutputStream()) {
                os.write(payloadBytes);
            }
            
            int responseCode = connection.getResponseCode();
            if (responseCode == 204) {
                logger.info("Discord webhook sent successfully");
                return true;
            } else {
                logger.warning("Discord webhook failed with response code: " + responseCode);
                return false;
            }
            
        } catch (Exception e) {
            logger.warning("Error sending Discord webhook: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Test webhook connection
     */
    public CompletableFuture<Boolean> testWebhook() {
        if (!enabled || webhookUrl.isEmpty()) {
            return CompletableFuture.completedFuture(false);
        }
        
        return CompletableFuture.supplyAsync(() -> {
            try {
                Map<String, Object> embed = new HashMap<>();
                embed.put("title", "✅ AI Moderator Test");
                embed.put("color", 3066993); // Green
                embed.put("description", "Webhook test successful! AI Moderator is connected to Discord.");
                
                Map<String, Object> footer = new HashMap<>();
                footer.put("text", serverName + " • AI Moderator");
                embed.put("footer", footer);
                
                Map<String, Object> payload = createWebhookPayload(embed);
                return sendWebhook(payload);
            } catch (Exception e) {
                logger.warning("Discord webhook test failed: " + e.getMessage());
                return false;
            }
        });
    }
    
    /**
     * Check if webhook is enabled
     */
    public boolean isEnabled() {
        return enabled && !webhookUrl.isEmpty();
    }
    
    /**
     * Get webhook configuration info
     */
    public Map<String, Object> getConfigInfo() {
        Map<String, Object> info = new HashMap<>();
        info.put("enabled", enabled);
        info.put("url_configured", !webhookUrl.isEmpty());
        info.put("username", username);
        info.put("server_name", serverName);
        return info;
    }
}
