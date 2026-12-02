package hospitalmanagementsystem.database;

import hospitalmanagementsystem.model.Doctor;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DoctorDAO {

    private static final Logger LOGGER = Logger.getLogger(DoctorDAO.class.getName());

    /** Kept for compatibility with existing project code. */
    public static String hashPassword(String rawPassword) {
        return PasswordHasher.hash(rawPassword);
    }

    public int insert(String name, String specialty, String username, String password) {
        return insertHashed(name, specialty, username, hashPassword(password));
    }

    /** Stores an already generated password hash so the model and database use the same value. */
    public int insertHashed(String name, String specialty, String username, String passwordHash) {
        if (isBlank(name) || isBlank(specialty) || isBlank(username) || isBlank(passwordHash)) {
            return -1;
        }

        String sql = "INSERT INTO accounts (NAME, SPEC, USERNAME, PASSWORD, ROLE) VALUES (?, ?, ?, ?, 'DOCTOR')";

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, name.trim());
            ps.setString(2, specialty.trim());
            ps.setString(3, username.trim());
            ps.setString(4, passwordHash);

            if (ps.executeUpdate() > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        return keys.getInt(1);
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not save doctor account.", e);
        }
        return -1;
    }

    /** Loads accounts; SQL errors are propagated so callers do not mistake failure for an empty table. */
    public List<Doctor> getAll() throws SQLException {
        List<Doctor> doctors = new ArrayList<>();
        String sql = "SELECT id, NAME, SPEC, USERNAME, PASSWORD, ROLE "
                + "FROM accounts WHERE ROLE = 'DOCTOR' ORDER BY id";

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                doctors.add(new Doctor(
                        rs.getInt("id"),
                        rs.getString("NAME"),
                        rs.getString("SPEC"),
                        rs.getString("USERNAME"),
                        rs.getString("PASSWORD"),
                        rs.getString("ROLE")
                ));
            }
        }
        return doctors;
    }

    /** Authenticates against MySQL, and upgrades legacy hashes after a successful login. */
    public Doctor authenticate(String username, String rawPassword) throws SQLException {
        if (isBlank(username) || rawPassword == null || rawPassword.isEmpty()) {
            return null;
        }

        String sql = "SELECT id, NAME, SPEC, USERNAME, PASSWORD, ROLE FROM accounts WHERE USERNAME = ?";
        int id;
        String name;
        String specialty;
        String storedPassword;
        String storedUsername;
        String role;

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                id = rs.getInt("id");
                name = rs.getString("NAME");
                specialty = rs.getString("SPEC");
                storedUsername = rs.getString("USERNAME");
                storedPassword = rs.getString("PASSWORD");
                role = rs.getString("ROLE");
            }

            if (!PasswordHasher.verify(rawPassword, storedPassword)) {
                return null;
            }

            if (PasswordHasher.needsUpgrade(storedPassword)) {
                String upgradedHash = PasswordHasher.hash(rawPassword);
                String updateSql = "UPDATE accounts SET PASSWORD = ? WHERE id = ?";
                try (PreparedStatement update = conn.prepareStatement(updateSql)) {
                    update.setString(1, upgradedHash);
                    update.setInt(2, id);
                    if (update.executeUpdate() == 1) {
                        storedPassword = upgradedHash;
                    } else {
                        LOGGER.warning("Login succeeded, but the legacy password hash could not be upgraded for account ID " + id + ".");
                    }
                }
            }
        }

        return new Doctor(id, name, specialty, storedUsername, storedPassword, role);
    }

    public boolean update(int id, String name, String specialty) {
        if (id <= 0 || isBlank(name) || isBlank(specialty)) {
            return false;
        }

        String sql = "UPDATE accounts SET NAME = ?, SPEC = ? WHERE id = ?";
        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, name.trim());
            ps.setString(2, specialty.trim());
            ps.setInt(3, id);
            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not update doctor account ID " + id + ".", e);
            return false;
        }
    }

    /** A doctor with any appointment history is retained so reports are not orphaned. */
    public boolean delete(int id) {
        if (id <= 0) {
            return false;
        }

        String hasAppointments = "SELECT 1 FROM appointments WHERE doctor_id = ? LIMIT 1";
        String deleteDoctor = "DELETE FROM accounts WHERE id = ?";

        try (Connection conn = DataBaseConnection.getConnection()) {
            try (PreparedStatement check = conn.prepareStatement(hasAppointments)) {
                check.setInt(1, id);
                try (ResultSet rs = check.executeQuery()) {
                    if (rs.next()) {
                        return false;
                    }
                }
            }

            try (PreparedStatement delete = conn.prepareStatement(deleteDoctor)) {
                delete.setInt(1, id);
                return delete.executeUpdate() == 1;
            }

        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not delete doctor account ID " + id + ".", e);
            return false;
        }
    }

    public boolean usernameExists(String username) {
        if (isBlank(username)) {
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
            LOGGER.log(Level.SEVERE, "Could not check whether username exists.", e);
            return true;
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
