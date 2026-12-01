package hospitalmanagementsystem.database;

import hospitalmanagementsystem.model.Appointments;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class AppointmentDAO {

    // Gets the doctor's specialty from the appointment
    public static String resolveSpecialty(Appointments a) {
        String specialty = a.getSpecialty();
        if (specialty != null && !specialty.trim().isEmpty()) {
            return specialty.trim();
        }
        String doctor = a.getDoctorName();
        if (doctor != null) {
            int open = doctor.lastIndexOf('(');
            int close = doctor.lastIndexOf(')');
            if (open >= 0 && close > open) {
                return doctor.substring(open + 1, close).trim();
            }
        }
        return "";
    }

    // Saves an appointment to the database
    public boolean insert(Appointments a) {
        if (a == null || a.getPatientId() == null
                || a.getPatientName() == null || a.getPatientName().trim().isEmpty()) {
            return false;
        }

        int patientId;
        try {
            patientId = Integer.parseInt(a.getPatientId());
            if (patientId <= 0) {
                return false;
            }
        } catch (NumberFormatException e) {
            System.err.println("Invalid patient ID.");
            return false;
        }

        String sql = "INSERT INTO appointments "
                + "(patient_id, patient_name, patient_age, patient_gender, doctor_id, "
                + "doctor_name, specialty, medical_history, concern, "
                + "appointment_date, urgency_level, status, treatment) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, patientId);
            ps.setString(2, a.getPatientName());
            ps.setInt(3, a.getPatientAge());
            ps.setString(4, a.getPatientGender());
            ps.setInt(5, a.getDoctorId());
            ps.setString(6, a.getDoctorName());
            ps.setString(7, resolveSpecialty(a));
            ps.setString(8, a.getMedicalHistory());
            ps.setString(9, a.getConcern());
            ps.setString(10, a.getAppointmentDate());
            ps.setString(11, a.getUrgencyLevel());
            ps.setString(12, a.getStatus() == null ? Appointments.STATUS_WAITING : a.getStatus());
            ps.setString(13, a.getTreatment());

            if (ps.executeUpdate() > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        a.setAppointmentId(keys.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Could not save appointment: " + e.getMessage());
        }
        return false;
    }

    // Waiting appointments only (this is what the queue and the lists use)
    public List<Appointments> getAll() {
        return select("WHERE status IS NULL OR status = 'WAITING'");
    }

    // Finished visits of every patient (used by the summary report)
    public List<Appointments> getCompleted() {
        return select("WHERE status = 'DONE'");
    }

    // Every appointment of one patient, waiting and finished (used by the patient report)
    public List<Appointments> getByPatientId(int patientId) {
        return select("WHERE patient_id = ?", patientId);
    }

    // Marks an appointment as finished and saves the treatment; the row stays as history
    public boolean markDone(int appointmentId, String treatment) {
        String sql = "UPDATE appointments SET status = 'DONE', treatment = ? WHERE appointment_id = ?";
        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, treatment == null ? "" : treatment.trim());
            ps.setInt(2, appointmentId);
            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Could not complete appointment: " + e.getMessage());
            return false;
        }
    }

    // NEW: updates the patient details copied into the patient's appointment rows
    public boolean updatePatientDetails(int patientId, String name, int age, String gender) {
        String sql = "UPDATE appointments SET patient_name = ?, patient_age = ?, patient_gender = ? "
                + "WHERE patient_id = ?";
        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, name);
            ps.setInt(2, age);
            ps.setString(3, gender);
            ps.setInt(4, patientId);
            ps.executeUpdate();          // 0 rows is fine: the patient may have no appointments
            return true;

        } catch (SQLException e) {
            System.err.println("Could not update appointment details: " + e.getMessage());
            return false;
        }
    }

    // Deletes an appointment using its ID (cancelling it)
    public boolean delete(int appointmentId) {
        String sql = "DELETE FROM appointments WHERE appointment_id = ?";
        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, appointmentId);
            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Could not delete appointment: " + e.getMessage());
            return false;
        }
    }

    // Runs SELECT * FROM appointments with the given WHERE clause and parameters
    private List<Appointments> select(String where, Object... params) {
        List<Appointments> list = new ArrayList<>();
        String sql = "SELECT * FROM appointments " + where + " ORDER BY appointment_id";

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(readRow(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Could not load appointments: " + e.getMessage());
        }
        return list;
    }

    private Appointments readRow(ResultSet rs) throws SQLException {
        Appointments a = new Appointments(
                rs.getString("patient_name"),
                rs.getInt("patient_age"),
                rs.getString("patient_gender"),
                String.valueOf(rs.getInt("patient_id")),
                rs.getString("doctor_name"),
                rs.getString("specialty"),
                rs.getString("medical_history"),
                rs.getString("concern"),
                rs.getString("appointment_date"),
                rs.getString("urgency_level"));

        a.setAppointmentId(rs.getInt("appointment_id"));
        a.setDoctorId(rs.getInt("doctor_id"));
        String status = rs.getString("status");
        a.setStatus(status == null ? Appointments.STATUS_WAITING : status);
        a.setTreatment(rs.getString("treatment"));
        return a;
    }
}