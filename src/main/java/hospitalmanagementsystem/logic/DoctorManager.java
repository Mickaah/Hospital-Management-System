package hospitalmanagementsystem.logic;

import hospitalmanagementsystem.database.AppointmentDAO;
import hospitalmanagementsystem.database.DoctorDAO;
import hospitalmanagementsystem.model.Appointments;
import hospitalmanagementsystem.model.Doctor;

import java.util.ArrayList;
import java.util.List;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DoctorManager {

    private static final Logger LOGGER = Logger.getLogger(DoctorManager.class.getName());
    private static DoctorManager instance;

    private final ArrayList<Doctor> doctorList = new ArrayList<>();
    private final DoctorDAO doctorDAO = new DoctorDAO();
    private final AppointmentDAO appointmentDAO = new AppointmentDAO();

    private DoctorManager() {
        loadDoc();
    }

    public static synchronized DoctorManager getInstance() {
        if (instance == null) {
            instance = new DoctorManager();
        }
        return instance;
    }

    // Load doctors from the accounts table
    private synchronized void loadDoc() {
        try {
            // Load into a temporary list first. If MySQL fails, keep the current
            // in-memory list instead of clearing all doctors from the application.
            List<Doctor> loadedDoctors = doctorDAO.getAll();
            doctorList.clear();
            doctorList.addAll(loadedDoctors);
            rebuildAssignments();
            LOGGER.info("Doctors loaded: " + doctorList.size());
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Failed to load doctor accounts. Existing in-memory data was preserved.", e);
        }
    }

    /** Refreshes the cached doctor list from MySQL. */
    public synchronized boolean reloadDoctors() {
        try {
            List<Doctor> loadedDoctors = doctorDAO.getAll();
            doctorList.clear();
            doctorList.addAll(loadedDoctors);
            rebuildAssignments();
            return true;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not refresh doctor accounts.", e);
            return false;
        }
    }

    // Rebuild doctor-patient assignments from waiting appointments
    private void rebuildAssignments() {

        List<Appointments> appointments = appointmentDAO.getAll();

        if (appointments == null) {
            return;
        }

        for (Appointments appointment : appointments) {

            if (appointment.getDoctorId() <= 0) {
                continue;
            }

            Doctor doctor = searchDoctor(appointment.getDoctorId());

            if (doctor != null) {
                try {
                    int patientId = Integer.parseInt(
                        appointment.getPatientId()
                    );

                    doctor.assignPatient(patientId);

                } catch (NumberFormatException e) {
                    LOGGER.log(Level.WARNING,
                            "Invalid patient ID in appointment: {0}",
                            appointment.getPatientId());
                }
            }
        }
    }

    // Return a copy of the doctor list
    public ArrayList<Doctor> getDoc() {
        return new ArrayList<>(doctorList);
    }

    // Add doctor to memory
    public void addDoctor(Doctor doctor) {

        if (doctor == null) {
            return;
        }

        if (searchDoctor(doctor.getId()) != null) {
            return;
        }

        doctorList.add(doctor);

        System.out.println("Doctor added: " + doctor);
    }

    // Register a new doctor and save to database
    public Doctor registerDoctor(
        String name,
        String specialty,
        String username,
        String password
    ) {

        if (isBlank(name) ||
            isBlank(specialty) ||
            isBlank(username) ||
            isBlank(password) ||
            password.length() < 8) {

            return null;
        }

        name = name.trim();
        specialty = specialty.trim();
        username = username.trim();

        if (name.length() > 100 || specialty.length() > 100 || username.length() > 50) {
            return null;
        }

        if (doctorDAO.usernameExists(username)) {
            return null;
        }

        // Generate the hash once so the database row and in-memory model use
        // exactly the same salted PBKDF2 value.
        String passwordHash = DoctorDAO.hashPassword(password);
        int id = doctorDAO.insertHashed(
            name,
            specialty,
            username,
            passwordHash
        );

        if (id <= 0) {
            return null;
        }

        Doctor doctor = new Doctor(
            id,
            name,
            specialty,
            username,
            passwordHash,
            "DOCTOR"
        );

        doctorList.add(doctor);

        System.out.println("Doctor registered: " + doctor);

        return doctor;
    }

    // Update doctor information
    public boolean updateDoctor(int id, String name, String specialty) {

        Doctor doctor = searchDoctor(id);

        if (doctor == null ||
            isBlank(name) ||
            isBlank(specialty)) {

            return false;
        }

        name = name.trim();
        specialty = specialty.trim();

        if (!doctorDAO.update(id, name, specialty)) {
            return false;
        }

        doctor.setName(name);
        doctor.setSpecialty(specialty);

        System.out.println("Doctor updated successfully.");

        return true;
    }

    // Doctor login
    public synchronized Doctor login(String username, String password) {
        if (isBlank(username) || isBlank(password)) {
            return null;
        }

        try {
            // Authenticate against MySQL, not a possibly stale in-memory copy.
            // Legacy plain-text and SHA-256 passwords are upgraded after login.
            Doctor authenticated = doctorDAO.authenticate(username.trim(), password);
            if (authenticated == null) {
                return null;
            }

            if ("ADMIN".equalsIgnoreCase(authenticated.getRole())) {
                return authenticated;
            }

            for (int i = 0; i < doctorList.size(); i++) {
                if (doctorList.get(i).getId() == authenticated.getId()) {
                    for (Integer patientId : doctorList.get(i).getAssignedPatientIds()) {
                        authenticated.assignPatient(patientId);
                    }
                    doctorList.set(i, authenticated);
                    return authenticated;
                }
            }

            doctorList.add(authenticated);
            return authenticated;

        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Doctor login could not reach the database.", e);
            return null;
        }
    }

    // Search doctor by ID
    public Doctor searchDoctor(int id) {

        for (Doctor doctor : doctorList) {

            if (doctor.getId() == id) {
                return doctor;
            }
        }

        return null;
    }

    // Search doctors by name or specialty
    public List<Doctor> searchDoctorsByName(String keyword) {

        List<Doctor> matched = new ArrayList<>();

        if (isBlank(keyword)) {
            return matched;
        }

        String search = keyword.trim().toLowerCase();

        for (Doctor doctor : doctorList) {

            String doctorInfo = String.valueOf(doctor).toLowerCase();

            if (doctorInfo.contains(search)) {
                matched.add(doctor);
            }
        }

        return matched;
    }

    // Assign patient to doctor
    public boolean assignPatientToDoctor(int doctorId, int patientId) {

        Doctor doctor = searchDoctor(doctorId);

        if (doctor == null) {
            System.out.println("Doctor not found.");
            return false;
        }

        doctor.assignPatient(patientId);

        System.out.println(
            "Patient ID " + patientId +
            " assigned to " + doctor
        );

        return true;
    }

    // Search doctors by specialty
    public List<Doctor> getDoctorsBySpecialty(String specialty) {

        List<Doctor> matchedDoctors = new ArrayList<>();

        if (isBlank(specialty)) {
            return matchedDoctors;
        }

        for (Doctor doctor : doctorList) {

            if (doctor.getSpecialty() != null &&
                doctor.getSpecialty().equalsIgnoreCase(specialty.trim())) {

                matchedDoctors.add(doctor);
            }
        }

        return matchedDoctors;
    }

    // Remove a doctor only when no appointment history references the account.
    // DoctorDAO performs this check against every appointment status.
    public synchronized boolean removeDoctor(int id) {
        Doctor doctor = searchDoctor(id);
        if (doctor == null || !doctorDAO.delete(id)) {
            return false;
        }

        doctorList.remove(doctor);
        LOGGER.info("Doctor deleted successfully: ID " + id);
        return true;
    }

    // Return all doctors
    public List<Doctor> getAllDoctors() {
        return new ArrayList<>(doctorList);
    }

    // Display all doctors
    public void displayAllDoctors() {

        if (doctorList.isEmpty()) {
            System.out.println("No doctors registered.");
            return;
        }

        System.out.println("--- Hospital Doctor Directory ---");

        for (Doctor doctor : doctorList) {

            System.out.println(
                "ID: " + doctor.getId() +
                " | " + doctor +
                " | Patients Assigned: " +
                doctor.getAssignedPatientIds().size()
            );
        }
    }

    // Check empty or blank strings
    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}