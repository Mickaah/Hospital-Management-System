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
            if (patientBST.insert(p)) patientHash.put(p.getId(), p);
        }
        for (Appointments a : appointmentDAO.getAll()) {   // getAll() = WAITING only
            appointments.addAppointment(a);
            history.add(a);
            Patient p = patientOf(a);
            if (p != null) p.getAppointments().add(a);
        }
    }

    // Finds the registered patient of an appointment (hash lookup), or null
    private Patient patientOf(Appointments a) {
        try {
            return patientHash.get(Integer.parseInt(a.getPatientId()));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // Finds the copy of an appointment that this class holds, by its database ID.
    // (GUI screens often load their own copies, so == / equals would not match.)
    private Appointments findAppointment(Appointments a) {
        if (a == null) return null;
        if (a.getAppointmentId() > 0) {
            for (Appointments x : history) {
                if (x.getAppointmentId() == a.getAppointmentId()) return x;
            }
        }
        return history.contains(a) ? a : null;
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
        if (p == null || patientHash.containsKey(p.getId()) || !patientDAO.insert(p)) return false;
        patientBST.insert(p);
        return patientHash.put(p.getId(), p);
    }

    // NEW: edits a patient. The BST and hash table hold the SAME Patient object and the ID
    // never changes, so changing the object keeps both structures correct.
    public boolean updatePatient(int id, String name, int age, String gender, String medicalHistory) {
        Patient p = patientHash.get(id);
        if (p == null || name == null || name.trim().isEmpty() || age <= 0 || age > 120) return false;

        String oldName = p.getName(), oldGender = p.getGender(), oldHistory = p.getMedicalHistory();
        int oldAge = p.getAge();

        p.setName(name.trim());
        p.setAge(age);
        p.setGender(gender);
        p.setMedicalHistory(medicalHistory);

        // save the patient row, then the copies of the details stored in appointment rows
        if (patientDAO.update(p) && appointmentDAO.updatePatientDetails(id, p.getName(), age, gender)) {
            for (Appointments a : p.getAppointments()) {
                a.setPatientName(p.getName());
                a.setPatientAge(age);
                a.setPatientGender(gender);
            }
            return true;
        }

        // database failed: undo so memory and database stay the same
        p.setName(oldName);
        p.setAge(oldAge);
        p.setGender(oldGender);
        p.setMedicalHistory(oldHistory);
        patientDAO.update(p);
        return false;
    }

    // NEW: finds patients whose name contains the keyword (scan of the BST's sorted list)
    public List<Patient> searchPatientsByName(String keyword) {
        List<Patient> result = new ArrayList<>();
        if (keyword == null || keyword.trim().isEmpty()) return result;
        String k = keyword.trim().toLowerCase();
        for (Patient p : patientBST.inOrder()) {
            if (p.getName() != null && p.getName().toLowerCase().contains(k)) result.add(p);
        }
        return result;
    }

    // A patient who still has appointments (waiting OR finished) cannot be removed
    public boolean removePatient(int id) {
        Patient p = patientHash.get(id);
        if (p == null || !p.getAppointments().isEmpty()
                || !appointmentDAO.getByPatientId(id).isEmpty()
                || !patientDAO.delete(id)) return false;
        patientHash.remove(id);
        return patientBST.remove(id);
    }

    // ---------------- appointments ----------------

    public boolean addAppointment(Appointments a, Patient p, Doctor d) {
        Patient registered = (a == null) ? null : patientOf(a);
        if (registered == null) return false;

        if (d != null) a.setDoctorId(d.getId());       // CHANGED: link to the doctor BEFORE saving
        if (!appointmentDAO.insert(a)) return false;

        appointments.addAppointment(a);
        history.add(a);
        registered.getAppointments().add(a);
        if (d != null) d.assignPatient(registered.getId());
        return true;
    }

    // CHANGED: finds the appointment by ID so it is really removed from the heap, the list
    // and the patient, even when the GUI passes its own copy
    public boolean removeAppointment(Appointments a) {
        if (a == null) return false;
        if (a.getAppointmentId() > 0 && !appointmentDAO.delete(a.getAppointmentId())) return false;

        Appointments mine = findAppointment(a);
        Appointments target = (mine != null) ? mine : a;
        appointments.removeAppointment(target);
        history.remove(target);
        Patient p = patientOf(target);
        if (p != null) p.getAppointments().remove(target);
        return true;
    }

    // CHANGED: takes the most urgent waiting appointment, saves it as DONE with the doctor's
    // treatment notes, and removes it from the queue. If the database fails, it goes back
    // into the queue.
    public Appointments processNextAppointment(String treatment) {
        Appointments a = appointments.processNextAppointment();
        if (a == null) return null;

        String notes = (treatment == null) ? "" : treatment.trim();
        if (a.getAppointmentId() > 0 && !appointmentDAO.markDone(a.getAppointmentId(), notes)) {
            appointments.addAppointment(a);
            return null;
        }

        a.setStatus(Appointments.STATUS_DONE);
        a.setTreatment(notes);
        history.remove(a);
        Patient p = patientOf(a);
        if (p != null) p.getAppointments().remove(a);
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

    // NEW: every visit of one patient, waiting and finished (patient visit report)
    public List<Appointments> getVisitsOf(int patientId) {
        return appointmentDAO.getByPatientId(patientId);
    }

    // NEW: finished visits with the treatment given (treatment report)
    public List<Appointments> getCompletedTreatments() {
        return appointmentDAO.getCompleted();
    }

    /** @deprecated builds a java.util copy, not your own heap. Use getAppointmentsInPriorityOrder()
     *  and delete this once no class calls it. */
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