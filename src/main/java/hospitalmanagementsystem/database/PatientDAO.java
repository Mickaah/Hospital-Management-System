package hospitalmanagementsystem.database;

import hospitalmanagementsystem.model.Patient;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PatientDAO {

    // Saves a patient to the database
    public boolean insert(Patient p) {

        if (p == null || p.getId() <= 0
                || p.getName() == null
                || p.getName().trim().isEmpty()
                || p.getAge() <= 0) {
            return false;
        }

        String sql = "INSERT INTO patients "
                + "(id, name, age, gender, medical_history) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, p.getId());
            ps.setString(2, p.getName());
            ps.setInt(3, p.getAge());
            ps.setString(4, p.getGender());
            ps.setString(5, p.getMedicalHistory());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {

            System.err.println("Could not save patient: "
                    + e.getMessage());

            return false;
        }
    }

    // NEW: updates name, age, gender and medical history of an existing patient
    public boolean update(Patient p) {

        if (p == null || p.getId() <= 0
                || p.getName() == null
                || p.getName().trim().isEmpty()
                || p.getAge() <= 0) {
            return false;
        }

        String sql = "UPDATE patients "
                + "SET name = ?, age = ?, gender = ?, medical_history = ? "
                + "WHERE id = ?";

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, p.getName());
            ps.setInt(2, p.getAge());
            ps.setString(3, p.getGender());
            ps.setString(4, p.getMedicalHistory());
            ps.setInt(5, p.getId());

            // >= 0: MySQL may report 0 rows when nothing actually changed
            return ps.executeUpdate() >= 0;

        } catch (SQLException e) {

            System.err.println("Could not update patient: "
                    + e.getMessage());

            return false;
        }
    }

    // Loads all patients from the database
    public List<Patient> getAll() {

        List<Patient> patients = new ArrayList<>();

        String sql = "SELECT id, name, age, gender, medical_history "
                + "FROM patients ORDER BY id";

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                Patient p = new Patient(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getInt("age"),
                        rs.getString("gender"),
                        rs.getString("medical_history")
                );

                patients.add(p);
            }

        } catch (SQLException e) {

            System.err.println("Could not load patients: "
                    + e.getMessage());
        }

        return patients;
    }

    // Deletes a patient using their ID
    public boolean delete(int id) {

        String sql = "DELETE FROM patients WHERE id = ?";

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {

            System.err.println("Could not delete patient: "
                    + e.getMessage());

            return false;
        }
    }
}