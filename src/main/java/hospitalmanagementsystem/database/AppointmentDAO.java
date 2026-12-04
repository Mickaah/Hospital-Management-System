package hospitalmanagementsystem.database;

import hospitalmanagementsystem.model.Appointments;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AppointmentDAO {

    private static final Logger LOGGER = Logger.getLogger(AppointmentDAO.class.getName());

    public static String resolveSpecialty(Appointments a) {
        if (a == null) {
            return "";
        }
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

    public boolean insert(Appointments a) {
        if (a == null || a.getPatientId() == null
                || a.getPatientName() == null || a.getPatientName().trim().isEmpty()) {
            return false;
        }

        int patientId;
        try {
            patientId = Integer.parseInt(a.getPatientId().trim());
            if (patientId <= 0) {
                return false;
            }
        } catch (NumberFormatException e) {
            LOGGER.log(Level.WARNING, "Invalid patient ID supplied for appointment.", e);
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
            ps.setString(2, a.getPatientName().trim());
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
            LOGGER.log(Level.SEVERE, "Could not save appointment.", e);
        }
        return false;
    }

    public List<Appointments> getAll() {
        return queryAppointments(
                "SELECT * FROM appointments WHERE status IS NULL OR status <> ? ORDER BY appointment_id ASC",
                ps -> ps.setString(1, Appointments.STATUS_DONE)
        );
    }

    /** Strict version for startup synchronization; SQL failure is not confused with an empty queue. */
    public List<Appointments> getAllStrict() throws SQLException {
        return queryAppointmentsStrict(
                "SELECT * FROM appointments WHERE status IS NULL OR status <> ? ORDER BY appointment_id ASC",
                ps -> ps.setString(1, Appointments.STATUS_DONE)
        );
    }

    public List<Appointments> getByPatientId(int patientId) {
        return queryAppointments(
                "SELECT * FROM appointments WHERE patient_id = ? ORDER BY appointment_id ASC",
                ps -> ps.setInt(1, patientId)
        );
    }

    public List<Appointments> getCompleted() {
        return queryAppointments(
                "SELECT * FROM appointments WHERE status = ? ORDER BY appointment_id ASC",
                ps -> ps.setString(1, Appointments.STATUS_DONE)
        );
    }

    public boolean markDone(int appointmentId, String treatment) {
        if (appointmentId <= 0 || treatment == null || treatment.trim().isEmpty()) {
            return false;
        }
        String sql = "UPDATE appointments SET status = ?, treatment = ? WHERE appointment_id = ?";
        return runUpdate(sql, "Could not mark appointment done: ", ps -> {
            ps.setString(1, Appointments.STATUS_DONE);
            ps.setString(2, treatment == null ? "" : treatment.trim());
            ps.setInt(3, appointmentId);
        });
    }

    /**
     * Updates the date of a WAITING appointment. Completed visits are kept
     * unchanged so their historical date remains accurate.
     */
    public boolean updateAppointmentDate(int appointmentId, String newDate) {
        if (appointmentId <= 0 || newDate == null || newDate.trim().isEmpty()) {
            return false;
        }

        final String date = newDate.trim();
        try {
            java.time.LocalDate.parse(date);
        } catch (java.time.format.DateTimeParseException ex) {
            LOGGER.log(Level.WARNING, "Invalid appointment date: " + date, ex);
            return false;
        }

        final String updateSql =
                "UPDATE appointments SET appointment_date = ? "
                + "WHERE appointment_id = ? "
                + "AND UPPER(TRIM(COALESCE(status, 'WAITING'))) <> 'DONE'";
        final String verifySql =
                "SELECT appointment_date, status FROM appointments WHERE appointment_id = ?";

        try (Connection conn = DataBaseConnection.getConnection()) {
            try (PreparedStatement update = conn.prepareStatement(updateSql)) {
                update.setString(1, date);
                update.setInt(2, appointmentId);
                int rows = update.executeUpdate();
                if (rows == 1) {
                    return true;
                }
            }

            // MySQL reports zero changed rows when the requested date is
            // already stored. Treat that as success, but reject missing/DONE rows.
            try (PreparedStatement verify = conn.prepareStatement(verifySql)) {
                verify.setInt(1, appointmentId);
                try (ResultSet rs = verify.executeQuery()) {
                    if (!rs.next()) {
                        LOGGER.warning("Appointment ID " + appointmentId + " was not found.");
                        return false;
                    }
                    String status = rs.getString("status");
                    String storedDate = rs.getString("appointment_date");
                    if (status != null && Appointments.STATUS_DONE.equalsIgnoreCase(status.trim())) {
                        LOGGER.warning("Appointment ID " + appointmentId + " is already DONE; date update rejected.");
                        return false;
                    }
                    return date.equals(storedDate == null ? "" : storedDate.trim());
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE,
                    "Could not update appointment_date for appointment ID " + appointmentId + ".", e);
            return false;
        }
    }

    public boolean updatePatientDetails(int patientId, String name, int age, String gender) {
        if (patientId <= 0 || name == null || name.trim().isEmpty() || age <= 0 || age > 120) {
            return false;
        }
        String sql = "UPDATE appointments SET patient_name = ?, patient_age = ?, patient_gender = ? WHERE patient_id = ?";
        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name.trim());
            ps.setInt(2, age);
            ps.setString(3, gender);
            ps.setInt(4, patientId);
            // Updating zero appointment rows is still a successful operation.
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not update appointment patient details.", e);
            return false;
        }
    }

    public boolean delete(int appointmentId) {
        if (appointmentId <= 0) {
            return false;
        }
        String sql = "DELETE FROM appointments WHERE appointment_id = ?";
        return runUpdate(sql, "Could not delete appointment: ", ps -> ps.setInt(1, appointmentId));
    }

    private boolean runUpdate(String sql, String errorPrefix, StatementBinder binder) {
        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, errorPrefix, e);
            return false;
        }
    }

    @FunctionalInterface
    private interface StatementBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private List<Appointments> queryAppointments(String sql, StatementBinder binder) {
        List<Appointments> list = new ArrayList<>();
        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not load appointments.", e);
        }
        return list;
    }

    private List<Appointments> queryAppointmentsStrict(String sql, StatementBinder binder)
            throws SQLException {
        List<Appointments> list = new ArrayList<>();
        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    private Appointments mapRow(ResultSet rs) throws SQLException {
        Appointments a = new Appointments(
                rs.getString("patient_name"),
                rs.getInt("patient_age"),
                rs.getString("patient_gender"),
                String.valueOf(rs.getInt("patient_id")),
                rs.getInt("doctor_id"),
                rs.getString("doctor_name"),
                rs.getString("specialty"),
                rs.getString("medical_history"),
                rs.getString("concern"),
                rs.getString("appointment_date"),
                rs.getString("urgency_level")
        );
        a.setAppointmentId(rs.getInt("appointment_id"));
        String status = rs.getString("status");
        a.setStatus((status == null || status.trim().isEmpty()) ? Appointments.STATUS_WAITING : status.trim());
        a.setTreatment(rs.getString("treatment"));
        return a;
    }
}