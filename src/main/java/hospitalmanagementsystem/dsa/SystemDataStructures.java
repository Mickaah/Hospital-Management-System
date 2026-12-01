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

public class SystemDataStructures {

    private static SystemDataStructures instance;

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
            instance.loadFromDatabase();
        }
        return instance;
    }

    private void loadFromDatabase() {
        if (!DataBaseConnection.initialize()) {
            System.err.println("Cannot load system data.");
            return;
        }
        for (Patient p : patientDAO.getAll()) {
            if (patientBST.insert(p)) {
                patientHash.put(p.getId(), p);
            }
        }
        syncWaitingFromDatabase();
    }

    // Loads any WAITING rows from MySQL that are not yet tracked in memory
    public synchronized void syncWaitingFromDatabase() {
        List<Appointments> dbWaiting = appointmentDAO.getAll();
        if (dbWaiting == null) {
            return;
        }
        for (Appointments a : dbWaiting) {
            if (findAppointment(a) != null) {
                continue;
            }
            appointments.addAppointment(a);
            history.add(a);
            Patient p = patientOf(a);
            if (p != null && !p.getAppointments().contains(a)) {
                p.getAppointments().add(a);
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
    public boolean updatePatient(int id, String name, int age, String gender, String medicalHistory) {
        Patient p = patientHash.get(id);
        if (p == null || name == null || name.trim().isEmpty() || age <= 0 || age > 120) {
            return false;
        }

        String oldName = p.getName(), oldGender = p.getGender(), oldHistory = p.getMedicalHistory();
        int oldAge = p.getAge();

        p.setName(name.trim());
        p.setAge(age);
        p.setGender(gender);
        p.setMedicalHistory(medicalHistory);

        // Save the patient row, then the copies of the details stored in appointment rows
        if (patientDAO.update(p) && appointmentDAO.updatePatientDetails(id, p.getName(), age, gender)) {
            for (Appointments a : p.getAppointments()) {
                a.setPatientName(p.getName());
                a.setPatientAge(age);
                a.setPatientGender(gender);
            }
            return true;
        }

        // Database failed: undo so memory and database stay the same
        p.setName(oldName);
        p.setAge(oldAge);
        p.setGender(oldGender);
        p.setMedicalHistory(oldHistory);
        patientDAO.update(p);
        return false;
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
        if (appointmentId <= 0) {
            return false;
        }
        String notes = (treatment == null) ? "" : treatment.trim();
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
        Appointments a = appointments.processNextAppointment();
        if (a == null) {
            return null;
        }

        String notes = (treatment == null) ? "" : treatment.trim();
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

    // Kept for existing callers
    public Appointments processNextAppointment() {
        return processNextAppointment("");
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