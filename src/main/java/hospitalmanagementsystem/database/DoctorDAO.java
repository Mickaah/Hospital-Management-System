package hospitalmanagementsystem.database;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DoctorDAO {

    public static String hashPassword(String rawPassword) {
        if (rawPassword == null) {
            return "";
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(rawPassword.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    public int insert(String name, String specialty, String username, String password) {
        String sql = "INSERT INTO accounts (NAME, SPEC, USERNAME, PASSWORD) VALUES (?, ?, ?, ?)";

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, name.trim());
            ps.setString(2, specialty.trim());
            ps.setString(3, username.trim());
            ps.setString(4, hashPassword(password));

            if (ps.executeUpdate() > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        return keys.getInt(1);
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Could not save doctor: " + e.getMessage());
        }
        return -1;
    }

    public boolean update(int id, String name, String specialty) {
        if (id <= 0) {
            return false;
        }
        String sql = "UPDATE accounts SET NAME = ?, SPEC = ? WHERE id = ?";

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, name.trim());
            ps.setString(2, specialty.trim());
            ps.setInt(3, id);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Could not update doctor: " + e.getMessage());
            return false;
        }
    }

    public boolean delete(int id) {
        if (id <= 0) {
            return false;
        }
        String sql = "DELETE FROM accounts WHERE id = ?";

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Could not delete doctor: " + e.getMessage());
            return false;
        }
    }

    public boolean usernameExists(String username) {
        if (username == null || username.trim().isEmpty()) {
            return true;
        }
        String sql = "SELECT 1 FROM accounts WHERE USERNAME = ?";

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (SQLException e) {
            System.err.println("Could not check username: " + e.getMessage());
            return true;
        }
    }
}