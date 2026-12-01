package hospitalmanagementsystem.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

// Saves doctor changes to the accounts table (DoctorManager still does the loading)
public class DoctorDAO {

    // Adds a doctor and returns the new ID, or -1 if it failed (assumes accounts.id is AUTO_INCREMENT)
    public int insert(String name, String specialty, String username, String password) {
        String sql = "INSERT INTO accounts (NAME, SPEC, USERNAME, PASSWORD) VALUES (?, ?, ?, ?)";
        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, name);
            ps.setString(2, specialty);
            ps.setString(3, username);
            ps.setString(4, password);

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

    // Changes a doctor's name and specialty
    public boolean update(int id, String name, String specialty) {
        String sql = "UPDATE accounts SET NAME = ?, SPEC = ? WHERE id = ?";
        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, name);
            ps.setString(2, specialty);
            ps.setInt(3, id);
            return ps.executeUpdate() >= 0;   // MySQL may report 0 rows when nothing changed

        } catch (SQLException e) {
            System.err.println("Could not update doctor: " + e.getMessage());
            return false;
        }
    }

    // Deletes a doctor using their ID
    public boolean delete(int id) {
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

    // Is this username already taken?
    public boolean usernameExists(String username) {
        String sql = "SELECT 1 FROM accounts WHERE USERNAME = ?";
        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            System.err.println("Could not check username: " + e.getMessage());
            return true;   // when unsure, do not allow a possible duplicate
        }
    }
}