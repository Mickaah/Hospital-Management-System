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
        for (Appointments a : appointmentDAO.getAll()) {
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

    // A patient who still has appointments cannot be removed
    public boolean removePatient(int id) {
        Patient p = patientHash.get(id);
        if (p == null || !p.getAppointments().isEmpty() || !patientDAO.delete(id)) return false;
        patientHash.remove(id);
        return patientBST.remove(id);
    }

    public boolean addAppointment(Appointments a, Patient p, Doctor d) {
        Patient registered = (a == null) ? null : patientOf(a);
        if (registered == null || !appointmentDAO.insert(a)) return false;
        appointments.addAppointment(a);
        history.add(a);
        registered.getAppointments().add(a);
        if (d != null) d.assignPatient(registered.getId());
        return true;
    }

    public boolean removeAppointment(Appointments a) {
        if (a == null || (a.getAppointmentId() > 0 && !appointmentDAO.delete(a.getAppointmentId()))) return false;
        appointments.removeAppointment(a);
        history.remove(a);
        Patient p = patientOf(a);
        if (p != null) p.getAppointments().remove(a);
        return true;
    }

    public Appointments processNextAppointment() {
        return appointments.processNextAppointment();
    }

    public List<Appointments> getAppointmentHistory() {
        return new ArrayList<>(history);
    }

    public List<Appointments> getAppointmentsInPriorityOrder() {
        return appointments.getAllAppointments();
    }

    // Kept for existing callers: java.util copy of the queue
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
