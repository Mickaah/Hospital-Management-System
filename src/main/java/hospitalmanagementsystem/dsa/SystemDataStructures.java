package hospitalmanagementsystem.dsa;

import hospitalmanagementsystem.database.AppointmentDAO;
import hospitalmanagementsystem.database.DataBaseConnection;
import hospitalmanagementsystem.database.PatientDAO;
import hospitalmanagementsystem.model.Appointments;
import hospitalmanagementsystem.model.Doctor;
import hospitalmanagementsystem.model.Patient;
import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class SystemDataStructures {

    private static final Logger LOGGER = Logger.getLogger(SystemDataStructures.class.getName());
    private static SystemDataStructures instance;
    private boolean loadedFromDatabase;

    private final AppointmentPriorityQueue appointments = new AppointmentPriorityQueue(); // custom heap
    // WAITING appointments only (same as what the database getAll() returns).
    // Finished visits are read from the database (getCompleted / getByPatientId) for reports.
    private final List<Appointments> history = new ArrayList<>();
    private final PatientBST patientBST = new PatientBST();               // patients sorted by ID
    private final PatientHashTable patientHash = new PatientHashTable();  // quick patient verification
    private final PatientDAO patientDAO = new PatientDAO();
    private final AppointmentDAO appointmentDAO = new AppointmentDAO();

    // Returns the shared instance (loads saved data the first time)
    public static synchronized SystemDataStructures getInstance() {
        if (instance == null) {
            instance = new SystemDataStructures();
        }
        // Retry on later calls if MySQL was unavailable during initial startup.
        if (!instance.loadedFromDatabase) {
            instance.loadFromDatabase();
        }
        return instance;
    }

    private synchronized void loadFromDatabase() {
        if (loadedFromDatabase) {
            return;
        }
        if (!DataBaseConnection.initialize()) {
            LOGGER.severe("Cannot load system data. Database initialization check failed.");
            return;
        }
        try {
            // Read both datasets completely before mutating the in-memory structures.
            List<Patient> loadedPatients = patientDAO.getAll();
            List<Appointments> loadedAppointments = appointmentDAO.getAllStrict();

            for (Patient patient : loadedPatients) {
                if (patientBST.insert(patient)) {
                    patientHash.put(patient.getId(), patient);
                }
            }
            addWaitingAppointmentsToMemory(loadedAppointments);
            loadedFromDatabase = true;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not load database records. A later access will retry.", e);
        }
    }

    // Loads any WAITING rows from MySQL that are not yet tracked in memory
    public synchronized boolean syncWaitingFromDatabase() {
        final List<Appointments> dbWaiting;
        try {
            dbWaiting = appointmentDAO.getAllStrict();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not synchronize appointments. A later access will retry.", e);
            return false;
        }

        addWaitingAppointmentsToMemory(dbWaiting);
        return true;
    }

    private void addWaitingAppointmentsToMemory(List<Appointments> waitingAppointments) {
        for (Appointments appointment : waitingAppointments) {
            if (findAppointment(appointment) != null) {
                continue;
            }
            appointments.addAppointment(appointment);
            history.add(appointment);
            Patient patient = patientOf(appointment);
            if (patient != null && !patient.getAppointments().contains(appointment)) {
                patient.getAppointments().add(appointment);
            }
        }
    }

    // Finds the registered patient of an appointment (hash lookup), or null
    private Patient patientOf(Appointments a) {
        if (a == null || a.getPatientId() == null) {
            return null;
        }
        try {
            return patientHash.get(Integer.parseInt(a.getPatientId().trim()));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // Finds the copy of an appointment that this class holds, by its database ID.
    // (GUI screens often load their own copies, so == / equals would not match.)
    private Appointments findAppointment(Appointments a) {
        if (a == null) {
            return null;
        }
        if (a.getAppointmentId() > 0) {
            for (Appointments x : history) {
                if (x.getAppointmentId() == a.getAppointmentId()) {
                    return x;
                }
            }
        }
        return history.contains(a) ? a : null;
    }

    private Appointments findAppointmentById(int appointmentId) {
        if (appointmentId <= 0) {
            return null;
        }
        for (Appointments x : history) {
            if (x.getAppointmentId() == appointmentId) {
                return x;
            }
        }
        return null;
    }

    // ---------------- patients ----------------

    // Quick verification: hash lookup, O(1) average
    public boolean verifyPatientExists(int id) {
        return patientHash.containsKey(id);
    }

    public Patient findPatient(int id) {
        return patientHash.get(id);
    }

    public boolean addPatient(Patient p) {
        if (p == null || patientHash.containsKey(p.getId()) || !patientDAO.insert(p)) {
            return false;
        }
        patientBST.insert(p);
        return patientHash.put(p.getId(), p);
    }

    // Edits a patient. The BST and hash table hold the SAME Patient object and the ID
    // never changes, so changing the object keeps both structures correct.
    public synchronized boolean updatePatient(int id, String name, int age, String gender, String medicalHistory) {
        Patient patient = patientHash.get(id);
        if (patient == null || name == null || name.trim().isEmpty() || age <= 0 || age > 120) {
            return false;
        }

        // Keep the database update atomic. In particular, updating the patient
        // must still succeed when the patient has no appointment rows yet.
        if (!patientDAO.updateWithAppointmentSnapshots(
                id, name.trim(), age, gender, medicalHistory)) {
            return false;
        }

        patient.setName(name.trim());
        patient.setAge(age);
        patient.setGender(gender);
        patient.setMedicalHistory(medicalHistory);

        for (Appointments appointment : patient.getAppointments()) {
            appointment.setPatientName(patient.getName());
            appointment.setPatientAge(age);
            appointment.setPatientGender(gender);
        }
        return true;
    }

    // Finds patients whose name contains the keyword (scan of the BST's sorted list)
    public List<Patient> searchPatientsByName(String keyword) {
        List<Patient> result = new ArrayList<>();
        if (keyword == null || keyword.trim().isEmpty()) {
            return result;
        }
        String k = keyword.trim().toLowerCase();
        for (Patient p : patientBST.inOrder()) {
            if (p.getName() != null && p.getName().toLowerCase().contains(k)) {
                result.add(p);
            }
        }
        return result;
    }

    // A patient who still has appointments (waiting OR finished) cannot be removed
    public boolean removePatient(int id) {
        Patient p = patientHash.get(id);
        if (p == null || !p.getAppointments().isEmpty()
                || !appointmentDAO.getByPatientId(id).isEmpty()
                || !patientDAO.delete(id)) {
            return false;
        }
        patientHash.remove(id);
        return patientBST.remove(id);
    }

    // ---------------- appointments ----------------

    public synchronized boolean addAppointment(Appointments a, Patient p, Doctor d) {
        if (a == null) {
            return false;
        }
        Patient registered = patientOf(a);
        if (registered == null) {
            return false;
        }

        // If already loaded from DB with an appointmentId, avoid re-inserting into MySQL
        if (a.getAppointmentId() > 0 && findAppointmentById(a.getAppointmentId()) != null) {
            return false;
        }

        if (d != null) {
            a.setDoctorId(d.getId()); // Link to the doctor BEFORE saving
        }
        if (a.getAppointmentId() <= 0 && !appointmentDAO.insert(a)) {
            return false;
        }

        appointments.addAppointment(a);
        if (!history.contains(a)) {
            history.add(a);
        }
        if (!registered.getAppointments().contains(a)) {
            registered.getAppointments().add(a);
        }
        if (d != null) {
            d.assignPatient(registered.getId());
        }
        return true;
    }

    /**
     * Updates a waiting appointment date in MySQL and in the in-memory copy.
     * The Priority Queue compares urgency and appointment ID, not date, so
     * changing the date does not require rebuilding the heap.
     */
    public synchronized boolean updateAppointmentDate(int appointmentId, String newDate) {
        if (appointmentId <= 0 || newDate == null || newDate.trim().isEmpty()) {
            return false;
        }

        final java.time.LocalDate parsedDate;
        try {
            parsedDate = java.time.LocalDate.parse(newDate.trim());
        } catch (java.time.format.DateTimeParseException ex) {
            return false;
        }
        if (parsedDate.isBefore(java.time.LocalDate.now())) {
            return false;
        }

        // Persist first. Do not change memory if the database update fails.
        if (!appointmentDAO.updateAppointmentDate(appointmentId, parsedDate.toString())) {
            return false;
        }

        Appointments target = findAppointmentById(appointmentId);
        if (target != null) {
            target.setAppointmentDate(parsedDate.toString());
        }
        return true;
    }

    // Finds the appointment by ID so it is really removed from the heap, the list
    // and the patient, even when the GUI passes its own copy
    public synchronized boolean removeAppointment(Appointments a) {
        if (a == null) {
            return false;
        }
        if (a.getAppointmentId() > 0 && !appointmentDAO.delete(a.getAppointmentId())) {
            return false;
        }

        Appointments mine = findAppointment(a);
        Appointments target = (mine != null) ? mine : a;
        appointments.removeAppointment(target);
        history.remove(target);
        Patient p = patientOf(target);
        if (p != null) {
            p.getAppointments().remove(target);
        }
        return true;
    }

    // Marks a specific appointment DONE in MySQL (keeping the row for reports) and removes it from waiting structures
    public synchronized boolean completeAppointmentById(int appointmentId, String treatment) {
        if (appointmentId <= 0 || treatment == null || treatment.trim().isEmpty()) {
            return false;
        }
        String notes = treatment.trim();
        if (!appointmentDAO.markDone(appointmentId, notes)) {
            return false;
        }

        Appointments target = findAppointmentById(appointmentId);
        if (target != null) {
            appointments.removeAppointment(target);
            target.setStatus(Appointments.STATUS_DONE);
            target.setTreatment(notes);
            history.remove(target);
            Patient p = patientOf(target);
            if (p != null) {
                p.getAppointments().remove(target);
            }
        }
        return true;
    }

    // Takes the most urgent waiting appointment, saves it as DONE with the doctor's
    // treatment notes, and removes it from the queue. If the database fails, it goes back
    // into the queue.
    public synchronized Appointments processNextAppointment(String treatment) {
        // Validate before removing anything from the priority queue.
        if (treatment == null || treatment.trim().isEmpty()) {
            return null;
        }

        String notes = treatment.trim();
        Appointments a = appointments.processNextAppointment();
        if (a == null) {
            return null;
        }

        if (a.getAppointmentId() > 0 && !appointmentDAO.markDone(a.getAppointmentId(), notes)) {
            appointments.addAppointment(a);
            return null;
        }

        a.setStatus(Appointments.STATUS_DONE);
        a.setTreatment(notes);
        history.remove(a);
        Patient p = patientOf(a);
        if (p != null) {
            p.getAppointments().remove(a);
        }
        return a;
    }

    // Kept for compatibility. A visit cannot be completed without treatment notes.
    // Use processNextAppointment(String treatment) instead.
    @Deprecated
    public Appointments processNextAppointment() {
        return null;
    }

    // ---------------- lists and reports ----------------

    public List<Appointments> getAppointmentHistory() {
        return new ArrayList<>(history);
    }

    public List<Appointments> getAppointmentsInPriorityOrder() {
        return appointments.getAllAppointments();
    }

    // Every visit of one patient, waiting and finished (patient visit report)
    public List<Appointments> getVisitsOf(int patientId) {
        return appointmentDAO.getByPatientId(patientId);
    }

    // Finished visits with the treatment given (treatment report)
    public List<Appointments> getCompletedTreatments() {
        return appointmentDAO.getCompleted();
    }

    @Deprecated
    public PriorityQueue<Appointments> getAppointmentPriorityQueue() {
        return new PriorityQueue<>(appointments.getAllAppointments());
    }

    // All patients sorted by ID (in-order traversal of the BST)
    public List<Patient> getAllPatientsSorted() {
        return patientBST.inOrder();
    }

    public PatientBST getPatientBST() {
        return patientBST;
    }
}