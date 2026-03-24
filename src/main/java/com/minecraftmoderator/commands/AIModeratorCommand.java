package com.minecraftmoderator.commands;

import com.minecraftmoderator.MinecraftAIModerator;
import com.minecraftmoderator.utils.DatabaseManager;
import com.minecraftmoderator.moderation.Violation;
import com.minecraftmoderator.config.ConfigManager;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class AIModeratorCommand implements CommandExecutor, TabCompleter {
    
    private final MinecraftAIModerator plugin;
    
    public AIModeratorCommand(MinecraftAIModerator plugin) {
        this.plugin = plugin;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("aimoderator.admin")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to use this command.");
            return true;
        }
        
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "reload":
                handleReload(sender);
                break;
                
            case "stats":
                handleStats(sender, args);
                break;
                
            case "test":
                handleTest(sender, args);
                break;
                
            case "info":
                handleInfo(sender);
                break;
                
            default:
                sendHelp(sender);
                break;
        }
        
        return true;
    }
    
    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "=== AI Moderator Commands ===");
        sender.sendMessage(ChatColor.YELLOW + "/aimoderator reload " + ChatColor.WHITE + "- Reload configuration");
        sender.sendMessage(ChatColor.YELLOW + "/aimoderator stats " + ChatColor.WHITE + "- Show moderation statistics");
        sender.sendMessage(ChatColor.YELLOW + "/aimoderator stats <player> " + ChatColor.WHITE + "- Show player statistics");
        sender.sendMessage(ChatColor.YELLOW + "/aimoderator test <message> " + ChatColor.WHITE + "- Test message moderation");
        sender.sendMessage(ChatColor.YELLOW + "/aimoderator info " + ChatColor.WHITE + "- Show plugin information");
    }
    
    private void handleReload(CommandSender sender) {
        try {
            plugin.reloadPluginConfig();
            sender.sendMessage(ChatColor.GREEN + "✓ AI Moderator configuration reloaded!");
        } catch (Exception e) {
            sender.sendMessage(ChatColor.RED + "✗ Failed to reload configuration: " + e.getMessage());
        }
    }
    
    private void handleStats(CommandSender sender, String[] args) {
        DatabaseManager databaseManager = plugin.getDatabaseManager();
        
        if (args.length >= 2) {
            // Player-specific stats
            String playerName = args[1];
            Player target = plugin.getServer().getPlayer(playerName);
            
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Player '" + playerName + "' not found.");
                return;
            }
            
            Map<String, Object> stats = databaseManager.getPlayerStats(target.getUniqueId());
            displayPlayerStats(sender, target.getName(), stats);
            
        } else {
            // Overall stats
            Map<String, Object> stats = databaseManager.getOverallStats();
            displayOverallStats(sender, stats);
        }
    }
    
    private void displayPlayerStats(CommandSender sender, String playerName, Map<String, Object> stats) {
        sender.sendMessage(ChatColor.GOLD + "=== Statistics for " + playerName + " ===");
        sender.sendMessage(ChatColor.YELLOW + "Total Violations: " + ChatColor.WHITE + stats.get("totalViolations"));
        sender.sendMessage(ChatColor.YELLOW + "Last 24 Hours: " + ChatColor.WHITE + stats.get("violationCount24h"));
        sender.sendMessage(ChatColor.YELLOW + "Last 7 Days: " + ChatColor.WHITE + stats.get("violationCount7d"));
        
        String lastViolation = (String) stats.get("lastViolation");
        if (lastViolation != null) {
            sender.sendMessage(ChatColor.YELLOW + "Last Violation: " + ChatColor.WHITE + lastViolation);
        } else {
            sender.sendMessage(ChatColor.GREEN + "No violations recorded!");
        }
    }
    
    private void displayOverallStats(CommandSender sender, Map<String, Object> stats) {
        sender.sendMessage(ChatColor.GOLD + "=== AI Moderator Statistics ===");
        sender.sendMessage(ChatColor.YELLOW + "Total Violations: " + ChatColor.WHITE + stats.get("totalViolations"));
        
        @SuppressWarnings("unchecked")
        Map<String, Integer> violationsByType = (Map<String, Integer>) stats.get("violationsByType");
        if (violationsByType != null && !violationsByType.isEmpty()) {
            sender.sendMessage(ChatColor.AQUA + "Violations by Type:");
            for (Map.Entry<String, Integer> entry : violationsByType.entrySet()) {
                sender.sendMessage(ChatColor.YELLOW + "  " + formatType(entry.getKey()) + ": " + ChatColor.WHITE + entry.getValue());
            }
        }
        
        @SuppressWarnings("unchecked")
        Map<String, Integer> violationsBySeverity = (Map<String, Integer>) stats.get("violationsBySeverity");
        if (violationsBySeverity != null && !violationsBySeverity.isEmpty()) {
            sender.sendMessage(ChatColor.AQUA + "Violations by Severity:");
            for (Map.Entry<String, Integer> entry : violationsBySeverity.entrySet()) {
                sender.sendMessage(ChatColor.YELLOW + "  " + entry.getKey() + ": " + ChatColor.WHITE + entry.getValue());
            }
        }
    }
    
    private String formatType(String type) {
        return type.toLowerCase().replace("_", " ");
    }
    
    private void handleTest(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /aimoderator test <message>");
            return;
        }
        
        String testMessage = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be used by players.");
            return;
        }
        
        Player player = (Player) sender;
        
        // Test the message
        Violation violation = plugin.getModerationEngine().checkMessage(player, testMessage);
        
        if (violation != null) {
            sender.sendMessage(ChatColor.RED + "✗ Violation Detected:");
            sender.sendMessage(ChatColor.YELLOW + "  Type: " + ChatColor.WHITE + violation.getType().toString().toLowerCase().replace("_", " "));
            sender.sendMessage(ChatColor.YELLOW + "  Reason: " + ChatColor.WHITE + violation.getReason());
            sender.sendMessage(ChatColor.YELLOW + "  Severity: " + ChatColor.WHITE + violation.getSeverity().toString());
            if (violation.getMatchedText() != null) {
                sender.sendMessage(ChatColor.YELLOW + "  Matched: " + ChatColor.WHITE + violation.getMatchedText());
            }
        } else {
            sender.sendMessage(ChatColor.GREEN + "✓ No violations detected in message.");
        }
    }
    
    private void handleInfo(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "=== Minecraft AI Moderator ===");
        sender.sendMessage(ChatColor.YELLOW + "Version: " + ChatColor.WHITE + "1.0.0");
        sender.sendMessage(ChatColor.YELLOW + "Author: " + ChatColor.WHITE + "MinecraftAIModerator");
        sender.sendMessage(ChatColor.YELLOW + "Description: " + ChatColor.WHITE + "AI-powered chat moderation");
        
        // Show enabled features
        ConfigManager config = plugin.getConfigManager();
        sender.sendMessage(ChatColor.AQUA + "Enabled Features:");
        sender.sendMessage(ChatColor.YELLOW + "  Profanity Filter: " + (config.isProfanityFilterEnabled() ? ChatColor.GREEN + "ON" : ChatColor.RED + "OFF"));
        sender.sendMessage(ChatColor.YELLOW + "  Spam Detection: " + (config.isSpamDetectionEnabled() ? ChatColor.GREEN + "ON" : ChatColor.RED + "OFF"));
        sender.sendMessage(ChatColor.YELLOW + "  Inappropriate Content: " + (config.isInappropriateFilterEnabled() ? ChatColor.GREEN + "ON" : ChatColor.RED + "OFF"));
        sender.sendMessage(ChatColor.YELLOW + "  Advertising Filter: " + (config.isAdvertisingFilterEnabled() ? ChatColor.GREEN + "ON" : ChatColor.RED + "OFF"));
        sender.sendMessage(ChatColor.YELLOW + "  Caps Spam Detection: " + (config.isCapsSpamEnabled() ? ChatColor.GREEN + "ON" : ChatColor.RED + "OFF"));
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("aimoderator.admin")) {
            return Collections.emptyList();
        }
        
        if (args.length == 1) {
            List<String> subCommands = Arrays.asList("reload", "stats", "test", "info");
            return subCommands.stream()
                    .filter(cmd -> cmd.toLowerCase().startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        
        if (args.length == 2 && args[0].equalsIgnoreCase("stats")) {
            // Tab complete for player names
            return plugin.getServer().getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        }
        
        return Collections.emptyList();
    }
}
