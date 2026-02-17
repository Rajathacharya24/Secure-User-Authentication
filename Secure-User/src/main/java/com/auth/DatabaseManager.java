package com.auth;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Database manager for handling SQLite operations
 */
public class DatabaseManager {
    private static final String DB_URL = "jdbc:sqlite:database.db";
    private static final String USERS_TABLE = "users";

    /**
     * Initialize the database and create tables if they don't exist
     */
    public static void initializeDatabase() {
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            String createTableSQL = "CREATE TABLE IF NOT EXISTS " + USERS_TABLE + " (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "username TEXT NOT NULL UNIQUE," +
                    "email TEXT NOT NULL UNIQUE," +
                    "password_hash TEXT NOT NULL," +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                    ")";
            
            try (Statement stmt = conn.createStatement()) {
                stmt.execute(createTableSQL);
            }
            System.out.println("Database initialized successfully");
        } catch (SQLException e) {
            System.err.println("Error initializing database: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Register a new user in the database
     * @param user The user to register
     * @return true if registration was successful
     */
    public static boolean registerUser(User user) {
        String insertSQL = "INSERT INTO " + USERS_TABLE + 
                          " (username, email, password_hash, created_at, updated_at) " +
                          "VALUES (?, ?, ?, ?, ?)";
        
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(insertSQL)) {
            
            pstmt.setString(1, user.getUsername());
            pstmt.setString(2, user.getEmail());
            pstmt.setString(3, user.getPasswordHash());
            pstmt.setString(4, user.getCreatedAt().toString());
            pstmt.setString(5, user.getUpdatedAt().toString());
            
            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            if (e.getMessage().contains("UNIQUE constraint failed")) {
                System.err.println("Username or email already exists");
            } else {
                System.err.println("Error registering user: " + e.getMessage());
            }
            return false;
        }
    }

    /**
     * Find a user by username
     * @param username The username to search for
     * @return Optional containing the user if found
     */
    public static Optional<User> findUserByUsername(String username) {
        String selectSQL = "SELECT * FROM " + USERS_TABLE + " WHERE username = ?";
        
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(selectSQL)) {
            
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapResultSetToUser(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Error finding user by username: " + e.getMessage());
        }
        return Optional.empty();
    }

    /**
     * Find a user by email
     * @param email The email to search for
     * @return Optional containing the user if found
     */
    public static Optional<User> findUserByEmail(String email) {
        String selectSQL = "SELECT * FROM " + USERS_TABLE + " WHERE email = ?";
        
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(selectSQL)) {
            
            pstmt.setString(1, email);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapResultSetToUser(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Error finding user by email: " + e.getMessage());
        }
        return Optional.empty();
    }

    /**
     * Find a user by ID
     * @param userId The user ID to search for
     * @return Optional containing the user if found
     */
    public static Optional<User> findUserById(int userId) {
        String selectSQL = "SELECT * FROM " + USERS_TABLE + " WHERE id = ?";
        
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(selectSQL)) {
            
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapResultSetToUser(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Error finding user by ID: " + e.getMessage());
        }
        return Optional.empty();
    }

    /**
     * Map a ResultSet row to a User object
     */
    private static User mapResultSetToUser(ResultSet rs) throws SQLException {
        return new User(
            rs.getInt("id"),
            rs.getString("username"),
            rs.getString("email"),
            rs.getString("password_hash"),
            LocalDateTime.parse(rs.getString("created_at")),
            LocalDateTime.parse(rs.getString("updated_at"))
        );
    }
}
