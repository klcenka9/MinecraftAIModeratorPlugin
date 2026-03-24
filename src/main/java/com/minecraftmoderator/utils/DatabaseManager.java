package com.minecraftmoderator.utils;

import com.minecraftmoderator.MinecraftAIModerator;
import com.minecraftmoderator.moderation.Severity;
import com.minecraftmoderator.moderation.Violation;

import java.io.File;
import java.sql.*;
import java.util.*;
import java.util.logging.Logger;

public class DatabaseManager {
    
    private final Logger logger;
    private Connection connection;
    
    public DatabaseManager(File databaseFile) {
        this.logger = MinecraftAIModerator.getInstance().getPluginLogger();
        initializeDatabase(databaseFile);
    }
    
    private void initializeDatabase(File databaseFile) {
        try {
            // Load SQLite JDBC driver
            Class.forName("org.sqlite.JDBC");
            
            // Connect to database
            String url = "jdbc:sqlite:" + databaseFile.getAbsolutePath();
            connection = DriverManager.getConnection(url);
            
            logger.info("Connected to SQLite database: " + databaseFile.getName());
            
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
        
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(createViolationsTable);
            stmt.execute(createPlayerStatsTable);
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
            
            // Update player statistics
            updatePlayerStats(playerName, playerUuid);
            
        } catch (SQLException e) {
            logger.warning("Failed to log violation: " + e.getMessage());
        }
    }
    
    private void updatePlayerStats(String playerName, UUID playerUuid) {
        try {
            // Check if player exists in stats
            String checkPlayer = "SELECT * FROM player_stats WHERE player_uuid = ?";
            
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
            
            // Update violation counts for time periods
            updateViolationCounts(playerUuid);
            
        } catch (SQLException e) {
            logger.warning("Failed to update player stats: " + e.getMessage());
        }
    }
    
    private void updateViolationCounts(UUID playerUuid) {
        try {
            // Count violations in last 24 hours
            String count24h = "SELECT COUNT(*) FROM violations WHERE player_uuid = ? AND timestamp >= datetime('now', '-1 day')";
            int count24hValue = 0;
            
            try (PreparedStatement pstmt = connection.prepareStatement(count24h)) {
                pstmt.setString(1, playerUuid.toString());
                ResultSet rs = pstmt.executeQuery();
                if (rs.next()) {
                    count24hValue = rs.getInt(1);
                }
            }
            
            // Count violations in last 7 days
            String count7d = "SELECT COUNT(*) FROM violations WHERE player_uuid = ? AND timestamp >= datetime('now', '-7 days')";
            int count7dValue = 0;
            
            try (PreparedStatement pstmt = connection.prepareStatement(count7d)) {
                pstmt.setString(1, playerUuid.toString());
                ResultSet rs = pstmt.executeQuery();
                if (rs.next()) {
                    count7dValue = rs.getInt(1);
                }
            }
            
            // Update counts
            String updateCounts = "UPDATE player_stats \n" +
                "SET violation_count_24h = ?, violation_count_7d = ?\n" +
                "WHERE player_uuid = ?";
            
            try (PreparedStatement pstmt = connection.prepareStatement(updateCounts)) {
                pstmt.setInt(1, count24hValue);
                pstmt.setInt(2, count7dValue);
                pstmt.setString(3, playerUuid.toString());
                pstmt.executeUpdate();
            }
            
        } catch (SQLException e) {
            logger.warning("Failed to update violation counts: " + e.getMessage());
        }
    }
    
    public Map<String, Object> getPlayerStats(UUID playerUuid) {
        Map<String, Object> stats = new HashMap<>();
        
        try {
            String query = "SELECT * FROM player_stats WHERE player_uuid = ?";
            
            try (PreparedStatement pstmt = connection.prepareStatement(query)) {
                pstmt.setString(1, playerUuid.toString());
                ResultSet rs = pstmt.executeQuery();
                
                if (rs.next()) {
                    stats.put("totalViolations", rs.getInt("total_violations"));
                    stats.put("lastViolation", rs.getString("last_violation"));
                    stats.put("violationCount24h", rs.getInt("violation_count_24h"));
                    stats.put("violationCount7d", rs.getInt("violation_count_7d"));
                    stats.put("playerName", rs.getString("player_name"));
                } else {
                    // Return default stats for new players
                    stats.put("totalViolations", 0);
                    stats.put("lastViolation", null);
                    stats.put("violationCount24h", 0);
                    stats.put("violationCount7d", 0);
                }
            }
            
        } catch (SQLException e) {
            logger.warning("Failed to get player stats: " + e.getMessage());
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
                ResultSet rs = pstmt.executeQuery();
                
                while (rs.next()) {
                    Map<String, Object> violation = new HashMap<>();
                    violation.put("playerName", rs.getString("player_name"));
                    violation.put("message", rs.getString("message"));
                    violation.put("type", rs.getString("violation_type"));
                    violation.put("reason", rs.getString("reason"));
                    violation.put("severity", rs.getString("severity"));
                    violation.put("timestamp", rs.getString("timestamp"));
                    violations.add(violation);
                }
            }
            
        } catch (SQLException e) {
            logger.warning("Failed to get recent violations: " + e.getMessage());
        }
        
        return violations;
    }
    
    public Map<String, Object> getOverallStats() {
        Map<String, Object> stats = new HashMap<>();
        
        try {
            // Total violations
            String totalQuery = "SELECT COUNT(*) FROM violations";
            try (Statement stmt = connection.createStatement();
                 ResultSet rs = stmt.executeQuery(totalQuery)) {
                if (rs.next()) {
                    stats.put("totalViolations", rs.getInt(1));
                }
            }
            
            // Violations by type
            String typeQuery = "SELECT violation_type, COUNT(*) FROM violations GROUP BY violation_type";
            Map<String, Integer> violationsByType = new HashMap<>();
            try (Statement stmt = connection.createStatement();
                 ResultSet rs = stmt.executeQuery(typeQuery)) {
                while (rs.next()) {
                    violationsByType.put(rs.getString(1), rs.getInt(2));
                }
            }
            stats.put("violationsByType", violationsByType);
            
            // Violations by severity
            String severityQuery = "SELECT severity, COUNT(*) FROM violations GROUP BY severity";
            Map<String, Integer> violationsBySeverity = new HashMap<>();
            try (Statement stmt = connection.createStatement();
                 ResultSet rs = stmt.executeQuery(severityQuery)) {
                while (rs.next()) {
                    violationsBySeverity.put(rs.getString(1), rs.getInt(2));
                }
            }
            stats.put("violationsBySeverity", violationsBySeverity);
            
        } catch (SQLException e) {
            logger.warning("Failed to get overall stats: " + e.getMessage());
        }
        
        return stats;
    }
    
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                logger.info("Database connection closed");
            }
        } catch (SQLException e) {
            logger.warning("Failed to close database connection: " + e.getMessage());
        }
    }
}
