package hospitalmanagementsystem.logic;

import hospitalmanagementsystem.database.AppointmentDAO;
import hospitalmanagementsystem.dsa.SystemDataStructures;
import hospitalmanagementsystem.model.Appointments;
import hospitalmanagementsystem.model.Doctor;
import hospitalmanagementsystem.model.Patient;
import java.util.ArrayList;
import java.util.List;

public class AppointmentManager {

    private static AppointmentManager instance;

    private final SystemDataStructures sds = SystemDataStructures.getInstance();
    private final AppointmentDAO appointmentDAO = new AppointmentDAO();

    private AppointmentManager() {
    }

    public static synchronized AppointmentManager getInstance() {
        if (instance == null) {
            instance = new AppointmentManager();
        }
        return instance;
    }

    public boolean addAppointment(Appointments a) {
        if (a == null || a.getPatientId() == null) {
            return false;
        }
        try {
            int patientId = Integer.parseInt(a.getPatientId().trim());
            Patient p = sds.findPatient(patientId);
            Doctor d = (a.getDoctorId() > 0)
                    ? DoctorManager.getInstance().searchDoctor(a.getDoctorId())
                    : null;
            return sds.addAppointment(a, p, d);
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public void removeAppointment(Appointments a) {
        sds.removeAppointment(a);
    }

    // Cancels an appointment everywhere: MySQL and the queue. Returns false if MySQL could not delete it.
    public boolean cancelAppointment(int appointmentId) {
        if (appointmentId <= 0) {
            return false;
        }
        for (Appointments a : sds.getAppointmentHistory()) {
            if (a.getAppointmentId() == appointmentId) {
                return sds.removeAppointment(a);
            }
        }
        return appointmentDAO.delete(appointmentId);
    }

    // Finishes an appointment: saves the treatment and marks it DONE in MySQL (the row stays as history),
    // and takes it out of the waiting queue. Returns false if MySQL could not update it.
    public boolean completeAppointment(int appointmentId, String treatment) {
        if (appointmentId <= 0 || treatment == null || treatment.trim().isEmpty()) {
            return false;
        }
        return sds.completeAppointmentById(appointmentId, treatment.trim());
    }

    /** Updates the date of a WAITING appointment, keeping MySQL and memory synchronized. */
    public boolean updateAppointmentDate(int appointmentId, String newDate) {
        if (appointmentId <= 0 || newDate == null || newDate.trim().isEmpty()) {
            return false;
        }
        try {
            java.time.LocalDate date = java.time.LocalDate.parse(newDate.trim());
            if (date.isBefore(java.time.LocalDate.now())) {
                return false;
            }
            return sds.updateAppointmentDate(appointmentId, date.toString());
        } catch (java.time.format.DateTimeParseException ex) {
            return false;
        }
    }

    public int generateNextAppointmentId() {
        int max = 0;
        for (Appointments a : sds.getAppointmentHistory()) {
            max = Math.max(max, a.getAppointmentId());
        }
        return max + 1;
    }

    public boolean appointmentIdExists(int appointmentId) {
        if (appointmentId <= 0) {
            return false;
        }
        for (Appointments a : sds.getAppointmentHistory()) {
            if (a.getAppointmentId() == appointmentId) {
                return true;
            }
        }
        return false;
    }

    // Returns the most urgent waiting appointment without completing it.
    // Completing a visit requires treatment notes through completeAppointment(...).
    public Appointments getNextUrgentAppointment() {
        return peekNextUrgentAppointment();
    }

    // Processes the next most urgent appointment only when treatment notes are provided.
    public Appointments processNextAppointment(String treatment) {
        if (treatment == null || treatment.trim().isEmpty()) {
            return null;
        }
        return sds.processNextAppointment(treatment.trim());
    }

    // Kept for compatibility; no-argument completion is disabled because treatment notes are required.
    @Deprecated
    public Appointments processNextAppointment() {
        return null;
    }

    public Appointments peekNextUrgentAppointment() {
        List<Appointments> ordered = sds.getAppointmentsInPriorityOrder();
        return ordered.isEmpty() ? null : ordered.get(0);
    }

    public List<Appointments> getAllAppointments() {
        return sds.getAppointmentHistory();
    }

    // The queue in priority order: urgency (highest first), then appointment ID
    public List<Appointments> getPriorityQueueAppointments() {
        return sds.getAppointmentsInPriorityOrder();
    }

    public List<Appointments> searchAppointments(String query) {
        String q = (query == null) ? "" : query.trim().toLowerCase();
        List<Appointments> results = new ArrayList<>();
        for (Appointments a : getAllAppointments()) {
            if (q.isEmpty()
                    || containsIgnoreCase(a.getPatientName(), q)
                    || containsIgnoreCase(a.getPatientId(), q)
                    || containsIgnoreCase(a.getDoctorName(), q)) {
                results.add(a);
            }
        }
        return results;
    }

    // Search for the appointment list: matches appointment ID, patient name/ID, doctor, specialty,
    // date, urgency or concern. Only waiting appointments, in priority order. A blank keyword returns all.
    public List<Appointments> searchWaitingAppointments(String keyword) {
        loadFromDatabase();
        String q = (keyword == null) ? "" : keyword.trim().toLowerCase();
        List<Appointments> results = new ArrayList<>();
        for (Appointments a : getPriorityQueueAppointments()) {
            if (q.isEmpty() || matches(a, q)) {
                results.add(a);
            }
        }
        return results;
    }

    private static boolean matches(Appointments a, String q) {
        String[] fields = {
            String.valueOf(a.getAppointmentId()),
            a.getPatientName(),
            a.getPatientId(),
            a.getDoctorName(),
            AppointmentDAO.resolveSpecialty(a),
            a.getAppointmentDate(),
            a.getUrgencyLevel(),
            a.getConcern()
        };
        for (String f : fields) {
            if (containsIgnoreCase(f, q)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsIgnoreCase(String value, String lowerQuery) {
        return value != null && value.toLowerCase().contains(lowerQuery);
    }

    // Syncs any new WAITING appointments from MySQL into SystemDataStructures without duplicating
    public void loadFromDatabase() {
        sds.syncWaitingFromDatabase();
    }

    // "Dr. Almazan (General Medicine)" becomes "almazan"
    private static String cleanDoctorName(String name) {
        if (name == null) {
            return "";
        }
        return name.toLowerCase()
                .replaceAll("\\(.*?\\)", "")
                .trim()
                .replaceAll("^dr\\.\\s*|^dr\\s+", "")
                .trim();
    }

    // Does the doctor text saved on an appointment belong to this doctor name? (names only)
    public static boolean doctorMatches(String bookedDoctorText, String doctorName) {
        String booked = cleanDoctorName(bookedDoctorText);
        String logged = cleanDoctorName(doctorName);
        return !booked.isEmpty() && !logged.isEmpty()
                && (booked.contains(logged) || logged.contains(booked));
    }

    // Waiting appointments booked under the given doctor, in priority order
    public List<Appointments> getAppointmentsForDoctor(String doctorName) {
        List<Appointments> results = new ArrayList<>();
        for (Appointments a : getPriorityQueueAppointments()) {
            if (doctorMatches(a.getDoctorName(), doctorName)) {
                results.add(a);
            }
        }
        return results;
    }
}