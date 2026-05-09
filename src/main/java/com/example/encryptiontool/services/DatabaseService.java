package com.example.encryptiontool.services;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class DatabaseService {
    private static DatabaseService instance;
    private static final String DB_URL = "jdbc:sqlite:encryption_tool.db";
    private Connection connection;

    private DatabaseService() {}

    public static DatabaseService getInstance() {
        if (instance == null) instance = new DatabaseService();
        return instance;
    }

    public void initialize() {
        try {
            connection = DriverManager.getConnection(DB_URL);
            createTables();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void createTables() throws SQLException {
        String historyTable = """
            CREATE TABLE IF NOT EXISTS history (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                operation TEXT NOT NULL,
                file_name TEXT NOT NULL,
                algorithm TEXT NOT NULL,
                status TEXT NOT NULL,
                timestamp TEXT NOT NULL,
                file_size TEXT
            )
        """;
        String keysTable = """
            CREATE TABLE IF NOT EXISTS keys (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                key_name TEXT NOT NULL,
                algorithm TEXT NOT NULL,
                key_data TEXT NOT NULL,
                created_at TEXT NOT NULL,
                notes TEXT
            )
        """;
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(historyTable);
            stmt.execute(keysTable);
        }
    }

    // History operations
    public void addHistory(String operation, String fileName, String algorithm, String status, String fileSize) {
        String sql = "INSERT INTO history (operation, file_name, algorithm, status, timestamp, file_size) VALUES (?,?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, operation);
            ps.setString(2, fileName);
            ps.setString(3, algorithm);
            ps.setString(4, status);
            ps.setString(5, LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            ps.setString(6, fileSize);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public List<String[]> getHistory() {
        List<String[]> list = new ArrayList<>();
        String sql = "SELECT id, operation, file_name, algorithm, status, timestamp, file_size FROM history ORDER BY id DESC";
        try (Statement stmt = connection.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new String[]{
                    String.valueOf(rs.getInt("id")),
                    rs.getString("operation"),
                    rs.getString("file_name"),
                    rs.getString("algorithm"),
                    rs.getString("status"),
                    rs.getString("timestamp"),
                    rs.getString("file_size")
                });
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public void clearHistory() {
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("DELETE FROM history");
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // Key operations
    public void addKey(String keyName, String algorithm, String keyData, String notes) {
        String sql = "INSERT INTO keys (key_name, algorithm, key_data, created_at, notes) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, keyName);
            ps.setString(2, algorithm);
            ps.setString(3, keyData);
            ps.setString(4, LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            ps.setString(5, notes);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public void addKey(String keyName, String algorithm, String keyData) {
        addKey(keyName, algorithm, keyData, "");
    }

    public String getKeyData(String keyName) {
        String sql = "SELECT key_data FROM keys WHERE key_name = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, keyName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("key_data");
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public List<String[]> getKeys() {
        List<String[]> list = new ArrayList<>();
        String sql = "SELECT id, key_name, algorithm, key_data, created_at, notes FROM keys ORDER BY id DESC";
        try (Statement stmt = connection.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new String[]{
                    String.valueOf(rs.getInt("id")),
                    rs.getString("key_name"),
                    rs.getString("algorithm"),
                    rs.getString("key_data"),
                    rs.getString("created_at"),
                    rs.getString("notes") == null ? "" : rs.getString("notes")
                });
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public void deleteKey(int id) {
        try (PreparedStatement ps = connection.prepareStatement("DELETE FROM keys WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public int getEncryptedCount() {
        return getCount("history", "operation='Encrypt' AND status='Success'");
    }

    public int getDecryptedCount() {
        return getCount("history", "operation='Decrypt' AND status='Success'");
    }

    public int getKeyCount() {
        return getCount("keys", "1=1");
    }

    private int getCount(String table, String where) {
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM " + table + " WHERE " + where)) {
            return rs.getInt(1);
        } catch (SQLException e) { return 0; }
    }
}
