package com.minecraftmoderator.commands;

import com.minecraftmoderator.MinecraftAIModerator;
import com.minecraftmoderator.utils.MuteManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class MuteCommand implements CommandExecutor, TabCompleter {
    
    private final MinecraftAIModerator plugin;
    private final MuteManager muteManager;
    
    public MuteCommand(MinecraftAIModerator plugin) {
        this.plugin = plugin;
        this.muteManager = plugin.getMuteManager();
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("aimoderator.mute")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to use this command.");
            return true;
        }
        
        if (args.length < 1) {
            sendHelp(sender);
            return true;
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "mute":
                handleMute(sender, args);
                break;
                
            case "unmute":
                handleUnmute(sender, args);
                break;
                
            case "list":
                handleList(sender);
                break;
                
            case "info":
                handleInfo(sender, args);
                break;
                
            default:
                sendHelp(sender);
                break;
        }
        
        return true;
    }
    
    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "=== Mute Commands ===");
        sender.sendMessage(ChatColor.YELLOW + "/mute mute <player> <minutes> [reason] " + ChatColor.WHITE + "- Mute player");
        sender.sendMessage(ChatColor.YELLOW + "/mute unmute <player> " + ChatColor.WHITE + "- Unmute player");
        sender.sendMessage(ChatColor.YELLOW + "/mute list " + ChatColor.WHITE + "- Show muted players");
        sender.sendMessage(ChatColor.YELLOW + "/mute info <player> " + ChatColor.WHITE + "- Show mute info");
        sender.sendMessage(ChatColor.GRAY + "Use 0 minutes for permanent mute");
    }
    
    private void handleMute(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(ChatColor.RED + "Usage: /mute mute <player> <minutes> [reason]");
            return;
        }
        
        String playerName = args[1];
        Player target = Bukkit.getPlayer(playerName);
        
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "Player '" + playerName + "' not found or offline.");
            return;
        }
        
        int minutes;
        try {
            minutes = Integer.parseInt(args[2]);
            if (minutes < 0) {
                sender.sendMessage(ChatColor.RED + "Minutes must be 0 or positive (0 = permanent).");
                return;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Invalid number: " + args[2]);
            return;
        }
        
        String reason = args.length > 3 ? 
            String.join(" ", Arrays.copyOfRange(args, 3, args.length)) : 
            "No reason provided";
        
        String mutedBy = sender.getName();
        
        boolean success = muteManager.mutePlayer(target, minutes, reason, mutedBy);
        
        if (success) {
            sender.sendMessage(ChatColor.GREEN + "✓ Muted " + target.getName() + 
                (minutes > 0 ? " for " + minutes + " minutes" : " permanently"));
            sender.sendMessage(ChatColor.GRAY + "Reason: " + reason);
            
            // Notify staff
            Bukkit.broadcast(ChatColor.RED + "[AI Moderator] " + ChatColor.WHITE + 
                target.getName() + " was muted by " + mutedBy + 
                (minutes > 0 ? " for " + minutes + " minutes" : " permanently"), 
                "aimoderator.notify");
        }
    }
    
    private void handleUnmute(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /mute unmute <player>");
            return;
        }
        
        String playerName = args[1];
        Player target = Bukkit.getPlayer(playerName);
        
        UUID targetUuid;
        if (target != null) {
            targetUuid = target.getUniqueId();
        } else {
            // Try to find offline player
            sender.sendMessage(ChatColor.RED + "Player must be online to unmute (use UUID for offline).");
            return;
        }
        
        boolean success = muteManager.unmutePlayer(targetUuid);
        
        if (success) {
            sender.sendMessage(ChatColor.GREEN + "✓ Unmuted " + playerName);
            
            // Notify staff
            Bukkit.broadcast(ChatColor.GREEN + "[AI Moderator] " + ChatColor.WHITE + 
                playerName + " was unmuted by " + sender.getName(), 
                "aimoderator.notify");
        } else {
            sender.sendMessage(ChatColor.YELLOW + playerName + " is not muted.");
        }
    }
    
    private void handleList(CommandSender sender) {
        Collection<MuteManager.MuteInfo> mutedPlayers = muteManager.getAllMutedPlayers();
        
        if (mutedPlayers.isEmpty()) {
            sender.sendMessage(ChatColor.GREEN + "No players are currently muted.");
            return;
        }
        
        sender.sendMessage(ChatColor.GOLD + "=== Muted Players (" + mutedPlayers.size() + ") ===");
        
        for (MuteManager.MuteInfo info : mutedPlayers) {
            String status = info.isPermanent() ? 
                ChatColor.RED + "[PERMANENT]" : 
                ChatColor.YELLOW + "[" + info.getFormattedDuration() + "]";
            
            sender.sendMessage(ChatColor.WHITE + "• " + info.getPlayerName() + " " + status);
            sender.sendMessage(ChatColor.GRAY + "  Reason: " + info.getReason());
            sender.sendMessage(ChatColor.GRAY + "  By: " + info.getMutedBy());
        }
    }
    
    private void handleInfo(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /mute info <player>");
            return;
        }
        
        String playerName = args[1];
        Player target = Bukkit.getPlayer(playerName);
        
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "Player not found.");
            return;
        }
        
        MuteManager.MuteInfo info = muteManager.getMuteInfo(target.getUniqueId());
        
        if (info == null) {
            sender.sendMessage(ChatColor.GREEN + playerName + " is not muted.");
            return;
        }
        
        sender.sendMessage(ChatColor.GOLD + "=== Mute Info: " + playerName + " ===");
        sender.sendMessage(ChatColor.YELLOW + "Status: " + ChatColor.RED + "MUTED");
        sender.sendMessage(ChatColor.YELLOW + "Duration: " + ChatColor.WHITE + 
            (info.isPermanent() ? "Permanent" : info.getFormattedDuration()));
        sender.sendMessage(ChatColor.YELLOW + "Reason: " + ChatColor.WHITE + info.getReason());
        sender.sendMessage(ChatColor.YELLOW + "Muted by: " + ChatColor.WHITE + info.getMutedBy());
        sender.sendMessage(ChatColor.YELLOW + "Muted at: " + ChatColor.WHITE + 
            new Date(info.getMuteStartTime()).toString());
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("aimoderator.mute")) {
            return Collections.emptyList();
        }
        
        if (args.length == 1) {
            return Arrays.asList("mute", "unmute", "list", "info").stream()
                    .filter(cmd -> cmd.toLowerCase().startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        
        if (args.length == 2) {
            if (args[0].equalsIgnoreCase("mute") || args[0].equalsIgnoreCase("info")) {
                // Return online players
                return Bukkit.getOnlinePlayers().stream()
                        .map(Player::getName)
                        .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                        .collect(Collectors.toList());
            }
            if (args[0].equalsIgnoreCase("unmute")) {
                // Return muted players
                return muteManager.getAllMutedPlayers().stream()
                        .map(MuteManager.MuteInfo::getPlayerName)
                        .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                        .collect(Collectors.toList());
            }
        }
        
        if (args.length == 3 && args[0].equalsIgnoreCase("mute")) {
            // Suggest common durations
            return Arrays.asList("5", "10", "15", "30", "60", "0")
                    .stream()
                    .filter(d -> d.startsWith(args[2]))
                    .collect(Collectors.toList());
        }
        
        return Collections.emptyList();
    }
}
