package hospitalmanagementsystem.logic;

import hospitalmanagementsystem.database.AppointmentDAO;
import hospitalmanagementsystem.database.DataBaseConnection;
import hospitalmanagementsystem.database.DoctorDAO;
import hospitalmanagementsystem.model.Appointments;
import hospitalmanagementsystem.model.Doctor;

import java.util.ArrayList;
import java.util.List;
import java.sql.*;
import javax.swing.JOptionPane;

public class DoctorManager {

    private static DoctorManager instance;
    private ArrayList<Doctor> doctorList = new ArrayList<>();
    private final DoctorDAO doctorDAO = new DoctorDAO();

    private DoctorManager() {
        loadDoc();
    }

    public static synchronized DoctorManager getInstance() {
        if (instance == null) {
            instance = new DoctorManager();
        }
        return instance;
    }

    // Load doctors from doctor_accs.accounts
    private void loadDoc() {
        doctorList.clear();

        String sql = "SELECT * FROM accounts";

        try (Connection conn = DataBaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                doctorList.add(new Doctor(
                    rs.getInt("id"),
                    rs.getString("NAME"),
                    rs.getString("SPEC"),
                    rs.getString("USERNAME"),
                    rs.getString("PASSWORD")
                ));
            }

            System.out.println("Doctors loaded: " + doctorList.size());

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(
                null,
                "Failed to load doctors: " + e.getMessage()
            );
            e.printStackTrace();
        }

        rebuildAssignments();
    }

    // NEW: Doctor.patients is kept in memory only, so rebuild it from the saved waiting appointments
    private void rebuildAssignments() {
        for (Appointments a : new AppointmentDAO().getAll()) {
            if (a.getDoctorId() <= 0) {
                continue;
            }
            Doctor doc = searchDoctor(a.getDoctorId());
            if (doc != null) {
                try {
                    doc.assignPatient(Integer.parseInt(a.getPatientId()));
                } catch (NumberFormatException ignored) {
                    // appointment without a numeric patient ID: skip it
                }
            }
        }
    }

    public ArrayList<Doctor> getDoc() {
        return doctorList;
    }

    // Old method: adds to memory ONLY (nothing is saved). Use registerDoctor() to save to the database.
    public void addDoctor(Doctor doctor) {
        if (doctor != null) {
            doctorList.add(doctor);
            System.out.println("Doctor registered: " + doctor);
        }
    }

    // NEW: saves a new doctor to the database, then adds it to the list. Returns the doctor, or null.
    public Doctor registerDoctor(String name, String specialty, String username, String password) {
        if (isBlank(name) || isBlank(specialty) || isBlank(username) || isBlank(password)) {
            return null;
        }
        if (doctorDAO.usernameExists(username.trim())) {
            return null;
        }
        int id = doctorDAO.insert(name.trim(), specialty.trim(), username.trim(), password);
        if (id <= 0) {
            return null;
        }
        Doctor doctor = new Doctor(id, name.trim(), specialty.trim(), username.trim(), password);
        doctorList.add(doctor);
        return doctor;
    }

    // NEW: changes a doctor's name and specialty (database first, then the list is reloaded)
    public boolean updateDoctor(int id, String name, String specialty) {
        if (searchDoctor(id) == null || isBlank(name) || isBlank(specialty)) {
            return false;
        }
        if (!doctorDAO.update(id, name.trim(), specialty.trim())) {
            return false;
        }
        loadDoc();   // note: a Doctor object kept by a logged-in screen is stale until the next log-in
        return true;
    }

    // Doctor login
    public Doctor login(String USERNAME, String PASSWORD) {
        for (Doctor doc : doctorList) {
            if (doc.checkLogin(USERNAME, PASSWORD)) {
                return doc;
            }
        }
        return null;
    }

    // Search doctor by ID
    public Doctor searchDoctor(int id) {
        for (Doctor doc : doctorList) {
            if (doc.getId() == id) {
                return doc;
            }
        }
        return null;
    }

    // NEW: search doctors by part of their name or specialty
    public List<Doctor> searchDoctorsByName(String keyword) {
        List<Doctor> matched = new ArrayList<>();
        if (isBlank(keyword)) {
            return matched;
        }
        String k = keyword.trim().toLowerCase();
        for (Doctor doc : doctorList) {
            if (String.valueOf(doc).toLowerCase().contains(k)) {   // toString has name and specialty
                matched.add(doc);
            }
        }
        return matched;
    }

    // Assign patient to doctor
    public boolean assignPatientToDoctor(int doctorId, int patientId) {
        Doctor doctor = searchDoctor(doctorId);

        if (doctor != null) {
            doctor.assignPatient(patientId);
            System.out.println(
                "Patient ID " + patientId +
                " assigned to " + doctor
            );
            return true;
        }

        System.out.println("Doctor ID " + doctorId + " not found.");
        return false;
    }

    // Search doctors by specialty
    public List<Doctor> getDoctorsBySpecialty(String specialty) {
        List<Doctor> matchedDoctors = new ArrayList<>();

        for (Doctor doc : doctorList) {
            if (doc.getSpecialty() != null &&
                doc.getSpecialty().equalsIgnoreCase(specialty)) {
                matchedDoctors.add(doc);
            }
        }

        return matchedDoctors;
    }

    // CHANGED: deletes from the database too. A doctor with waiting appointments cannot be removed.
    public boolean removeDoctor(int id) {
        Doctor doctor = searchDoctor(id);
        if (doctor == null) {
            return false;
        }
        for (Appointments a : new AppointmentDAO().getAll()) {
            if (a.getDoctorId() == id) {
                return false;
            }
        }
        if (!doctorDAO.delete(id)) {
            return false;
        }
        doctorList.remove(doctor);
        return true;
    }

    // Return all doctors
    public List<Doctor> getAllDoctors() {
        return doctorList;
    }

    // Display all doctors
    public void displayAllDoctors() {
        if (doctorList.isEmpty()) {
            System.out.println("No doctors registered.");
            return;
        }

        System.out.println("--- Hospital Doctor Directory ---");

        for (Doctor doc : doctorList) {
            System.out.println(
                "ID: " + doc.getId() +
                " | " + doc +
                " | Patients Assigned: " +
                doc.getAssignedPatientIds().size()
            );
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}