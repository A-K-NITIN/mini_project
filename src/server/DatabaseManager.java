package server;

import java.sql.*;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

public class DatabaseManager {
    private static final String URL = "jdbc:mysql://localhost:3306/secure_chat";
    private static final String USER = "root";
    private static final String PASSWORD = "123456789"; // Change this
    
    private Connection connection;

    public DatabaseManager() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            connection = DriverManager.getConnection(URL, USER, PASSWORD);
            System.out.println("Database connected successfully!");
        } catch (Exception e) {
            System.err.println("Database connection failed: " + e.getMessage());
        }
    }

    // Hash password using SHA-256
    private String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // Register new user
    public boolean registerUser(String username, String password, String publicKey, String privateKey) {
        String sql = "INSERT INTO users (username, password_hash, public_key, private_key) VALUES (?, ?, ?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, username);
            pstmt.setString(2, hashPassword(password));
            pstmt.setString(3, publicKey);
            pstmt.setString(4, privateKey);
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.err.println("Registration error: " + e.getMessage());
            return false;
        }
    }

    // Authenticate user
    public int authenticateUser(String username, String password) {
        String sql = "SELECT user_id FROM users WHERE username = ? AND password_hash = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, username);
            pstmt.setString(2, hashPassword(password));
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                int userId = rs.getInt("user_id");
                updateLastLogin(userId);
                return userId;
            }
        } catch (SQLException e) {
            System.err.println("Authentication error: " + e.getMessage());
        }
        return -1;
    }

    // Update last login time
    private void updateLastLogin(int userId) {
        String sql = "UPDATE users SET last_login = CURRENT_TIMESTAMP WHERE user_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Update login error: " + e.getMessage());
        }
    }

    // Get user's public key
    public String getPublicKey(String username) {
        String sql = "SELECT public_key FROM users WHERE username = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getString("public_key");
            }
        } catch (SQLException e) {
            System.err.println("Get public key error: " + e.getMessage());
        }
        return null;
    }

    // Get user's private key
    public String getPrivateKey(int userId) {
        String sql = "SELECT private_key FROM users WHERE user_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getString("private_key");
            }
        } catch (SQLException e) {
            System.err.println("Get private key error: " + e.getMessage());
        }
        return null;
    }

    // Save message
    public boolean saveMessage(int senderId, int receiverId, String encryptedContent) {
        String sql = "INSERT INTO messages (sender_id, receiver_id, encrypted_content) VALUES (?, ?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, senderId);
            pstmt.setInt(2, receiverId);
            pstmt.setString(3, encryptedContent);
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.err.println("Save message error: " + e.getMessage());
            return false;
        }
    }

    // Get user ID by username
    public int getUserId(String username) {
        String sql = "SELECT user_id FROM users WHERE username = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("user_id");
            }
        } catch (SQLException e) {
            System.err.println("Get user ID error: " + e.getMessage());
        }
        return -1;
    }

    // Get username by ID
    public String getUsername(int userId) {
        String sql = "SELECT username FROM users WHERE user_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getString("username");
            }
        } catch (SQLException e) {
            System.err.println("Get username error: " + e.getMessage());
        }
        return null;
    }

    // Get all registered users
    public List<String> getAllUsers() {
        List<String> users = new ArrayList<>();
        String sql = "SELECT username FROM users";
        try (Statement stmt = connection.createStatement()) {
            ResultSet rs = stmt.executeQuery(sql);
            while (rs.next()) {
                users.add(rs.getString("username"));
            }
        } catch (SQLException e) {
            System.err.println("Get all users error: " + e.getMessage());
        }
        return users;
    }

    // Add online user
    public void addOnlineUser(int userId, String ipAddress, int port) {
        String sql = "INSERT INTO online_users (user_id, ip_address, port) VALUES (?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE ip_address = ?, port = ?, login_time = CURRENT_TIMESTAMP";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setString(2, ipAddress);
            pstmt.setInt(3, port);
            pstmt.setString(4, ipAddress);
            pstmt.setInt(5, port);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Add online user error: " + e.getMessage());
        }
    }

    // Remove online user
    public void removeOnlineUser(int userId) {
        String sql = "DELETE FROM online_users WHERE user_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Remove online user error: " + e.getMessage());
        }
    }

    // Close connection
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            System.err.println("Close connection error: " + e.getMessage());
        }
    }
}