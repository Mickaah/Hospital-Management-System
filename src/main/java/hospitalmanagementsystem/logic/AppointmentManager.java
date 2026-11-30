package hospitalmanagementsystem.logic;

import hospitalmanagementsystem.database.AppointmentDAO;
import hospitalmanagementsystem.dsa.AppointmentPriorityQueue;
import hospitalmanagementsystem.model.Appointments;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AppointmentManager {
    private static AppointmentManager instance;

    // Custom heap: highest urgency first, then lowest appointment ID
    private final AppointmentPriorityQueue appointmentQueue = new AppointmentPriorityQueue();
    private final List<Appointments> appointmentHistory = new ArrayList<>();
    private final Set<Integer> knownAppointmentIds = new HashSet<>(); // O(1) duplicate-ID check

    private AppointmentManager() {
    }

    public static synchronized AppointmentManager getInstance() {
        if (instance == null) {
            instance = new AppointmentManager();
        }
        return instance;
    }

    // Returns false (and does nothing) if an appointment with the same ID already exists
    public boolean addAppointment(Appointments a) {
        if (a == null || !knownAppointmentIds.add(a.getAppointmentId())) {
            return false;
        }
        appointmentQueue.addAppointment(a);
        appointmentHistory.add(a);
        return true;
    }

    public void removeAppointment(Appointments a) {
        appointmentQueue.removeAppointment(a);
        if (appointmentHistory.remove(a)) {
            knownAppointmentIds.remove(a.getAppointmentId());
        }
    }

    // Cancels an appointment everywhere: MySQL and the queue. Returns false if MySQL could not delete it.
    public boolean cancelAppointment(int appointmentId) {
        if (appointmentId > 0 && !new AppointmentDAO().delete(appointmentId)) {
            return false;
        }
        for (Appointments a : new ArrayList<>(appointmentHistory)) {
            if (a.getAppointmentId() == appointmentId) {
                removeAppointment(a);
            }
        }
        return true;
    }

    // Finishes an appointment: saves the treatment and marks it DONE in MySQL (the row stays as history),
    // and takes it out of the waiting queue. Returns false if MySQL could not update it.
    public boolean completeAppointment(int appointmentId, String treatment) {
        if (!new AppointmentDAO().markDone(appointmentId, treatment)) {
            return false;
        }
        for (Appointments a : appointmentHistory) {
            if (a.getAppointmentId() == appointmentId) {
                appointmentQueue.removeAppointment(a);
                a.setStatus(Appointments.STATUS_DONE);
                a.setTreatment(treatment);
            }
        }
        return true;
    }

    public int generateNextAppointmentId() {
        int max = 0;
        for (Appointments a : appointmentHistory) {
            max = Math.max(max, a.getAppointmentId());
        }
        return max + 1;
    }

    public boolean appointmentIdExists(int appointmentId) {
        return knownAppointmentIds.contains(appointmentId);
    }

    // Removes and returns the most urgent appointment, or null if the queue is empty
    // (history and the ID set keep it, so IDs are not reused)
    public Appointments getNextUrgentAppointment() {
        return appointmentQueue.processNextAppointment();
    }

    public Appointments processNextAppointment() {
        return appointmentQueue.processNextAppointment();
    }

    public Appointments peekNextUrgentAppointment() {
        return appointmentQueue.peekNextAppointment();
    }

    public List<Appointments> getAllAppointments() {
        return appointmentHistory;
    }

    // The queue in priority order: urgency (highest first), then appointment ID
    public List<Appointments> getPriorityQueueAppointments() {
        return appointmentQueue.getAllAppointments();
    }

    public List<Appointments> searchAppointments(String query) {
        String q = query.toLowerCase();
        List<Appointments> results = new ArrayList<>();
        for (Appointments a : appointmentHistory) {
            if (a.getPatientName().toLowerCase().contains(q)
                    || a.getPatientId().toLowerCase().contains(q)
                    || a.getDoctorName().toLowerCase().contains(q)) {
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
        String[] fields = {String.valueOf(a.getAppointmentId()), a.getPatientName(), a.getPatientId(),
            a.getDoctorName(), AppointmentDAO.resolveSpecialty(a), a.getAppointmentDate(),
            a.getUrgencyLevel(), a.getConcern()};
        for (String f : fields) {
            if (f != null && f.toLowerCase().contains(q)) {
                return true;
            }
        }
        return false;
    }

    // Loads the appointments saved in MySQL; addAppointment skips IDs that are already loaded
    public void loadFromDatabase() {
        for (Appointments a : new AppointmentDAO().getAll()) {
            addAppointment(a);
        }
    }

    // "Dr. Almazan (General Medicine)" becomes "almazan"
    private static String cleanDoctorName(String name) {
        if (name == null) {
            return "";
        }
        return name.toLowerCase().replaceAll("\\(.*?\\)", "").trim().replaceAll("^dr\\.\\s*|^dr\\s+", "").trim();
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