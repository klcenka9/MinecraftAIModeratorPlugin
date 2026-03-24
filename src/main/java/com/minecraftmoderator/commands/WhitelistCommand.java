package com.minecraftmoderator.commands;

import com.minecraftmoderator.MinecraftAIModerator;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class WhitelistCommand implements CommandExecutor, TabCompleter {
    
    private final MinecraftAIModerator plugin;
    
    public WhitelistCommand(MinecraftAIModerator plugin) {
        this.plugin = plugin;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("aimoderator.whitelist")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to use this command.");
            return true;
        }
        
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "add":
                handleAdd(sender, args);
                break;
                
            case "remove":
                handleRemove(sender, args);
                break;
                
            case "list":
                handleList(sender);
                break;
                
            default:
                sendHelp(sender);
                break;
        }
        
        return true;
    }
    
    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "=== Whitelist Commands ===");
        sender.sendMessage(ChatColor.YELLOW + "/whitelist add <player> [reason] " + ChatColor.WHITE + "- Add player to whitelist");
        sender.sendMessage(ChatColor.YELLOW + "/whitelist remove <player> " + ChatColor.WHITE + "- Remove player from whitelist");
        sender.sendMessage(ChatColor.YELLOW + "/whitelist list " + ChatColor.WHITE + "- Show all whitelisted players");
    }
    
    private void handleAdd(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /whitelist add <player> [reason]");
            return;
        }
        
        String playerName = args[1];
        Player target = plugin.getServer().getPlayer(playerName);
        
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "Player '" + playerName + "' not found.");
            return;
        }
        
        String reason = args.length > 2 ? String.join(" ", Arrays.copyOfRange(args, 2, args.length)) : "No reason provided";
        
        // Add to whitelist
        plugin.getConfigManager().addToWhitelist(target.getUniqueId());
        
        // Notify sender
        sender.sendMessage(ChatColor.GREEN + "✓ Added " + target.getName() + " to whitelist.");
        if (!reason.equals("No reason provided")) {
            sender.sendMessage(ChatColor.GRAY + "Reason: " + reason);
        }
        
        // Notify player
        target.sendMessage(ChatColor.GREEN + "✓ You have been added to the moderation whitelist.");
        target.sendMessage(ChatColor.GRAY + "You are now exempt from automatic moderation.");
        
        // Log action
        plugin.getPluginLogger().info(sender.getName() + " added " + target.getName() + " to moderation whitelist. Reason: " + reason);
    }
    
    private void handleRemove(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /whitelist remove <player>");
            return;
        }
        
        String playerName = args[1];
        Player target = plugin.getServer().getPlayer(playerName);
        UUID targetUuid;
        
        if (target != null) {
            targetUuid = target.getUniqueId();
        } else {
            // Try to get UUID from offline player
            target = plugin.getServer().getOfflinePlayer(playerName).getPlayer();
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Player '" + playerName + "' not found.");
                return;
            }
            targetUuid = target.getUniqueId();
        }
        
        // Check if player is whitelisted
        if (!plugin.getConfigManager().isWhitelisted(targetUuid)) {
            sender.sendMessage(ChatColor.YELLOW + playerName + " is not on the whitelist.");
            return;
        }
        
        // Remove from whitelist
        plugin.getConfigManager().removeFromWhitelist(targetUuid);
        
        // Notify sender
        sender.sendMessage(ChatColor.GREEN + "✓ Removed " + playerName + " from whitelist.");
        
        // Notify player if online
        if (target != null && target.isOnline()) {
            target.sendMessage(ChatColor.YELLOW + "⚠ You have been removed from the moderation whitelist.");
            target.sendMessage(ChatColor.GRAY + "You are now subject to automatic moderation again.");
        }
        
        // Log action
        plugin.getPluginLogger().info(sender.getName() + " removed " + playerName + " from moderation whitelist.");
    }
    
    private void handleList(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "=== Moderation Whitelist ===");
        
        // Get all online whitelisted players
        List<Player> whitelistedPlayers = plugin.getServer().getOnlinePlayers().stream()
                .filter(player -> plugin.getConfigManager().isWhitelisted(player.getUniqueId()))
                .collect(Collectors.toList());
        
        if (whitelistedPlayers.isEmpty()) {
            sender.sendMessage(ChatColor.GRAY + "No online players are currently whitelisted.");
            return;
        }
        
        sender.sendMessage(ChatColor.YELLOW + "Whitelisted Players (" + whitelistedPlayers.size() + "):");
        for (Player player : whitelistedPlayers) {
            sender.sendMessage(ChatColor.WHITE + "  • " + player.getName() + 
                             (player.isOp() ? ChatColor.RED + " [OP]" : ""));
        }
        
        sender.sendMessage(ChatColor.GRAY + "Note: This list only shows online whitelisted players.");
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("aimoderator.whitelist")) {
            return Collections.emptyList();
        }
        
        if (args.length == 1) {
            List<String> subCommands = Arrays.asList("add", "remove", "list");
            return subCommands.stream()
                    .filter(cmd -> cmd.toLowerCase().startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        
        if (args.length == 2 && (args[0].equalsIgnoreCase("add") || args[0].equalsIgnoreCase("remove"))) {
            // Tab complete for player names
            return plugin.getServer().getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        }
        
        return Collections.emptyList();
    }
}
