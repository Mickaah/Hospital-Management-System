package hospitalmanagementsystem.database;

import hospitalmanagementsystem.model.Patient;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class PatientDAO {

    private static final Logger LOGGER = Logger.getLogger(PatientDAO.class.getName());

    private static boolean isValidPatient(Patient p) {
        return p != null
                && p.getId() > 0
                && p.getName() != null
                && !p.getName().trim().isEmpty()
                && p.getAge() > 0
                && p.getAge() <= 120;
    }

    public boolean insert(Patient p) {
        if (!isValidPatient(p)) {
            return false;
        }

        String sql = "INSERT INTO patients "
                + "(id, name, age, gender, medical_history) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, p.getId());
            ps.setString(2, p.getName().trim());
            ps.setInt(3, p.getAge());
            ps.setString(4, p.getGender());
            ps.setString(5, p.getMedicalHistory());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not save patient.", e);
            return false;
        }
    }

    public boolean update(Patient p) {
        if (!isValidPatient(p)) {
            return false;
        }

        String sql = "UPDATE patients "
                + "SET name = ?, age = ?, gender = ?, medical_history = ? "
                + "WHERE id = ?";

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, p.getName().trim());
            ps.setInt(2, p.getAge());
            ps.setString(3, p.getGender());
            ps.setString(4, p.getMedicalHistory());
            ps.setInt(5, p.getId());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not update patient.", e);
            return false;
        }
    }

    /**
     * Updates a patient's main row and the denormalized patient details saved
     * on appointment rows in one transaction. Zero matching appointment rows
     * is valid; a patient may not have any appointments yet.
     */
    public boolean updateWithAppointmentSnapshots(
            int patientId, String name, int age, String gender, String medicalHistory) {

        if (patientId <= 0 || name == null || name.trim().isEmpty()
                || age <= 0 || age > 120) {
            return false;
        }

        String patientSql = "UPDATE patients SET name = ?, age = ?, gender = ?, medical_history = ? WHERE id = ?";
        String appointmentSql = "UPDATE appointments SET patient_name = ?, patient_age = ?, patient_gender = ? WHERE patient_id = ?";

        try (Connection conn = DataBaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                boolean patientExists;
                try (PreparedStatement check = conn.prepareStatement(
                        "SELECT 1 FROM patients WHERE id = ? FOR UPDATE")) {
                    check.setInt(1, patientId);
                    try (ResultSet rs = check.executeQuery()) {
                        patientExists = rs.next();
                    }
                }

                if (!patientExists) {
                    conn.rollback();
                    return false;
                }

                try (PreparedStatement patientUpdate = conn.prepareStatement(patientSql)) {
                    patientUpdate.setString(1, name.trim());
                    patientUpdate.setInt(2, age);
                    patientUpdate.setString(3, gender);
                    patientUpdate.setString(4, medicalHistory);
                    patientUpdate.setInt(5, patientId);
                    patientUpdate.executeUpdate();
                }

                // It is fine for this update to affect zero rows.
                try (PreparedStatement appointmentUpdate = conn.prepareStatement(appointmentSql)) {
                    appointmentUpdate.setString(1, name.trim());
                    appointmentUpdate.setInt(2, age);
                    appointmentUpdate.setString(3, gender);
                    appointmentUpdate.setInt(4, patientId);
                    appointmentUpdate.executeUpdate();
                }

                conn.commit();
                return true;

            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not update patient and appointment snapshots for patient ID " + patientId + ".", e);
            return false;
        }
    }

    public List<Patient> getAll() throws SQLException {
        List<Patient> patients = new ArrayList<>();
        String sql = "SELECT id, name, age, gender, medical_history FROM patients ORDER BY id";

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Patient patient = new Patient(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getInt("age"),
                        rs.getString("gender"),
                        rs.getString("medical_history")
                );
                patients.add(patient);
            }
        }
        return patients;
    }

    public boolean delete(int id) {
        if (id <= 0) {
            return false;
        }

        String appointmentSql = "SELECT 1 FROM appointments WHERE patient_id = ? LIMIT 1";
        String deleteSql = "DELETE FROM patients WHERE id = ?";

        try (Connection conn = DataBaseConnection.getConnection()) {
            try (PreparedStatement check = conn.prepareStatement(appointmentSql)) {
                check.setInt(1, id);
                try (ResultSet rs = check.executeQuery()) {
                    if (rs.next()) {
                        return false;
                    }
                }
            }

            try (PreparedStatement delete = conn.prepareStatement(deleteSql)) {
                delete.setInt(1, id);
                return delete.executeUpdate() == 1;
            }

        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not delete patient ID " + id + ".", e);
            return false;
        }
    }

}