package com.minecraftmoderator.utils;

import com.minecraftmoderator.MinecraftAIModerator;
import com.minecraftmoderator.moderation.Violation;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.io.File;
import java.sql.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

public class DatabaseManager {
    
    private final Logger logger;
    private final Connection connection;
    
    public DatabaseManager(File databaseFile) throws SQLException {
        this.logger = Logger.getLogger("MinecraftAIModerator");
        
        try {
            // Load SQLite driver
            Class.forName("org.sqlite.JDBC");
            
            // Connect to database
            String url = "jdbc:sqlite:" + databaseFile.getAbsolutePath();
            connection = DriverManager.getConnection(url);
            
            logger.info("Connected to database: " + databaseFile.getAbsolutePath());
            
            // Create tables
            createTables();
            
        } catch (ClassNotFoundException e) {
            logger.severe("SQLite JDBC driver not found! Make sure it's included in the plugin.");
            throw new RuntimeException("SQLite JDBC driver not found", e);
        } catch (SQLException e) {
            logger.severe("Failed to connect to database: " + e.getMessage());
            throw new RuntimeException("Database connection failed", e);
        }
    }
    
    private void createTables() throws SQLException {
        // Create violations table
        String createViolationsTable = "CREATE TABLE IF NOT EXISTS violations (\n" +
            "    id INTEGER PRIMARY KEY AUTOINCREMENT,\n" +
            "    player_name TEXT NOT NULL,\n" +
            "    player_uuid TEXT NOT NULL,\n" +
            "    message TEXT NOT NULL,\n" +
            "    violation_type TEXT NOT NULL,\n" +
            "    reason TEXT NOT NULL,\n" +
            "    severity TEXT NOT NULL,\n" +
            "    matched_text TEXT,\n" +
            "    timestamp DATETIME DEFAULT CURRENT_TIMESTAMP\n" +
            ")";
        
        // Create player_stats table
        String createPlayerStatsTable = "CREATE TABLE IF NOT EXISTS player_stats (\n" +
            "    player_uuid TEXT PRIMARY KEY,\n" +
            "    player_name TEXT NOT NULL,\n" +
            "    total_violations INTEGER DEFAULT 0,\n" +
            "    last_violation DATETIME,\n" +
            "    violation_count_24h INTEGER DEFAULT 0,\n" +
            "    violation_count_7d INTEGER DEFAULT 0,\n" +
            "    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,\n" +
            "    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP\n" +
            ")";
        
        // Create mutes table
        String createMutesTable = "CREATE TABLE IF NOT EXISTS mutes (\n" +
            "    id INTEGER PRIMARY KEY AUTOINCREMENT,\n" +
            "    player_uuid TEXT NOT NULL,\n" +
            "    player_name TEXT NOT NULL,\n" +
            "    duration_minutes INTEGER NOT NULL,\n" +
            "    reason TEXT NOT NULL,\n" +
            "    muted_by TEXT NOT NULL,\n" +
            "    mute_start_time DATETIME DEFAULT CURRENT_TIMESTAMP\n" +
            ")";
        
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(createViolationsTable);
            stmt.execute(createPlayerStatsTable);
            stmt.execute(createMutesTable);
            logger.info("Database tables created successfully");
        }
    }
    
    public void logViolation(String playerName, UUID playerUuid, String message, Violation violation) {
        try {
            // Insert violation record
            String insertViolation = "INSERT INTO violations (player_name, player_uuid, message, violation_type, reason, severity, matched_text)\n" +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";
            
            try (PreparedStatement pstmt = connection.prepareStatement(insertViolation)) {
                pstmt.setString(1, playerName);
                pstmt.setString(2, playerUuid.toString());
                pstmt.setString(3, message);
                pstmt.setString(4, violation.getType().toString());
                pstmt.setString(5, violation.getReason());
                pstmt.setString(6, violation.getSeverity().toString());
                pstmt.setString(7, violation.getMatchedText());
                pstmt.executeUpdate();
            }
            
            // Update player stats
            updatePlayerStats(playerUuid, playerName);
            
            logger.info("Logged violation: " + playerName + " - " + violation.getType() + " - " + violation.getReason());
        } catch (SQLException e) {
            logger.warning("Failed to log violation: " + e.getMessage());
        }
    }
    
    public void logMute(UUID playerUuid, String playerName, int durationMinutes, String reason, String mutedBy) {
        try {
            String insertMute = "INSERT INTO mutes (player_uuid, player_name, duration_minutes, reason, muted_by, mute_start_time) " +
                              "VALUES (?, ?, ?, ?, ?, ?)";
            
            try (PreparedStatement pstmt = connection.prepareStatement(insertMute)) {
                pstmt.setString(1, playerUuid.toString());
                pstmt.setString(2, playerName);
                pstmt.setInt(3, durationMinutes);
                pstmt.setString(4, reason);
                pstmt.setString(5, mutedBy);
                pstmt.setLong(6, System.currentTimeMillis());
                pstmt.executeUpdate();
            }
            
            logger.info("Logged mute: " + playerName + " by " + mutedBy + 
                        " for " + (durationMinutes > 0 ? durationMinutes + " minutes" : "permanent"));
        } catch (SQLException e) {
            logger.warning("Failed to log mute: " + e.getMessage());
        }
    }
    
    private void updatePlayerStats(UUID playerUuid, String playerName) {
        try {
            // Check if player exists
            String checkPlayer = "SELECT player_uuid FROM player_stats WHERE player_uuid = ?";
            
            try (PreparedStatement pstmt = connection.prepareStatement(checkPlayer)) {
                pstmt.setString(1, playerUuid.toString());
                ResultSet rs = pstmt.executeQuery();
                
                if (rs.next()) {
                    // Update existing player
                    String updateStats = "UPDATE player_stats \n" +
                        "SET total_violations = total_violations + 1,\n" +
                        "    player_name = ?,\n" +
                        "    last_violation = CURRENT_TIMESTAMP,\n" +
                        "    updated_at = CURRENT_TIMESTAMP\n" +
                        "WHERE player_uuid = ?";
                    
                    try (PreparedStatement updateStmt = connection.prepareStatement(updateStats)) {
                        updateStmt.setString(1, playerName);
                        updateStmt.setString(2, playerUuid.toString());
                        updateStmt.executeUpdate();
                    }
                } else {
                    // Insert new player
                    String insertStats = "INSERT INTO player_stats (player_uuid, player_name, total_violations, last_violation)\n" +
                        "VALUES (?, ?, 1, CURRENT_TIMESTAMP)";
                    
                    try (PreparedStatement insertStmt = connection.prepareStatement(insertStats)) {
                        insertStmt.setString(1, playerUuid.toString());
                        insertStmt.setString(2, playerName);
                        insertStmt.executeUpdate();
                    }
                }
            }
            
            // Update violation counts
            updateViolationCounts(playerUuid);
            
        } catch (SQLException e) {
            logger.warning("Failed to update player stats: " + e.getMessage());
        }
    }
    
    private void updateViolationCounts(UUID playerUuid) {
        try {
            // Update 24h count
            String update24h = "UPDATE player_stats \n" +
                "SET violation_count_24h = (\n" +
                "    SELECT COUNT(*) FROM violations \n" +
                "    WHERE player_uuid = ? AND timestamp > datetime('now', '-24 hours')\n" +
                ")\n" +
                "WHERE player_uuid = ?";
            
            // Update 7d count
            String update7d = "UPDATE player_stats \n" +
                "SET violation_count_7d = (\n" +
                "    SELECT COUNT(*) FROM violations \n" +
                "    WHERE player_uuid = ? AND timestamp > datetime('now', '-7 days')\n" +
                ")\n" +
                "WHERE player_uuid = ?";
            
            try (PreparedStatement pstmt24h = connection.prepareStatement(update24h)) {
                pstmt24h.setString(1, playerUuid.toString());
                pstmt24h.setString(2, playerUuid.toString());
                pstmt24h.executeUpdate();
            }
            
            try (PreparedStatement pstmt7d = connection.prepareStatement(update7d)) {
                pstmt7d.setString(1, playerUuid.toString());
                pstmt7d.setString(2, playerUuid.toString());
                pstmt7d.executeUpdate();
            }
            
        } catch (SQLException e) {
            logger.warning("Failed to update violation counts: " + e.getMessage());
        }
    }
    
    public Map<String, Integer> getOverallStats() {
        Map<String, Integer> stats = new HashMap<>();
        
        try {
            String query = "SELECT \n" +
                "    (SELECT COUNT(*) FROM violations) as total_violations,\n" +
                "    (SELECT COUNT(*) FROM violations WHERE timestamp > datetime('now', '-24 hours')) as violations_24h,\n" +
                "    (SELECT COUNT(*) FROM violations WHERE timestamp > datetime('now', '-7 days')) as violations_7d";
            
            try (Statement stmt = connection.createStatement();
                 ResultSet rs = stmt.executeQuery(query)) {
                
                if (rs.next()) {
                    stats.put("total_violations", rs.getInt("total_violations"));
                    stats.put("violations_24h", rs.getInt("violations_24h"));
                    stats.put("violations_7d", rs.getInt("violations_7d"));
                }
            }
            
        } catch (SQLException e) {
            logger.warning("Failed to get overall stats: " + e.getMessage());
        }
        
        return stats;
    }
    
    public List<Map<String, Object>> getRecentViolations(int limit) {
        List<Map<String, Object>> violations = new ArrayList<>();
        
        try {
            String query = "SELECT player_name, message, violation_type, reason, severity, timestamp\n" +
                "FROM violations \n" +
                "ORDER BY timestamp DESC \n" +
                "LIMIT ?";
            
            try (PreparedStatement pstmt = connection.prepareStatement(query)) {
                pstmt.setInt(1, limit);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        Map<String, Object> violation = new HashMap<>();
                        violation.put("player_name", rs.getString("player_name"));
                        violation.put("message", rs.getString("message"));
                        violation.put("violation_type", rs.getString("violation_type"));
                        violation.put("reason", rs.getString("reason"));
                        violation.put("severity", rs.getString("severity"));
                        violation.put("timestamp", rs.getString("timestamp"));
                        violations.add(violation);
                    }
                }
            }
            
        } catch (SQLException e) {
            logger.warning("Failed to get recent violations: " + e.getMessage());
        }
        
        return violations;
    }
    
    public Map<String, Object> getPlayerStats(UUID playerUuid) {
        Map<String, Object> stats = new HashMap<>();
        
        try {
            String query = "SELECT \n" +
                "    total_violations,\n" +
                "    last_violation,\n" +
                "    violation_count_24h,\n" +
                "    violation_count_7d,\n" +
                "    player_name\n" +
                "FROM player_stats \n" +
                "WHERE player_uuid = ?";
            
            try (PreparedStatement pstmt = connection.prepareStatement(query)) {
                pstmt.setString(1, playerUuid.toString());
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        stats.put("player_name", rs.getString("player_name"));
                        stats.put("total_violations", rs.getInt("total_violations"));
                        stats.put("last_violation", rs.getString("last_violation"));
                        stats.put("violation_count_24h", rs.getInt("violation_count_24h"));
                        stats.put("violation_count_7d", rs.getInt("violation_count_7d"));
                    }
                }
            }
            
        } catch (SQLException e) {
            logger.warning("Failed to get player stats: " + e.getMessage());
        }
        
        return stats;
    }
    
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                logger.info("Database connection closed.");
            }
        } catch (SQLException e) {
            logger.warning("Failed to close database connection: " + e.getMessage());
        }
    }
}
