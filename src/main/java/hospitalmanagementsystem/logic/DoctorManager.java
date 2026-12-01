package hospitalmanagementsystem.logic;

import hospitalmanagementsystem.database.AppointmentDAO;
import hospitalmanagementsystem.database.DataBaseConnection;
import hospitalmanagementsystem.database.DoctorDAO;
import hospitalmanagementsystem.model.Appointments;
import hospitalmanagementsystem.model.Doctor;

import java.util.ArrayList;
import java.util.List;
import java.sql.*;

public class DoctorManager {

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
    private void loadDoc() {
        doctorList.clear();

        String sql = "SELECT * FROM accounts";

        try (Connection conn = DataBaseConnection.getConnection()) {

            if (conn == null) {
                throw new SQLException("Database connection failed.");
            }

            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    doctorList.add(new Doctor(
                        rs.getInt("id"),
                        rs.getString("NAME"),
                        rs.getString("SPEC"),
                        rs.getString("USERNAME"),
                        rs.getString("PASSWORD")
                    ));
                }
            }

            System.out.println("Doctors loaded: " + doctorList.size());

        } catch (SQLException e) {
            System.err.println("Failed to load doctors: " + e.getMessage());
        }

        rebuildAssignments();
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
                    System.err.println(
                        "Invalid patient ID: " +
                        appointment.getPatientId()
                    );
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
            isBlank(password)) {

            return null;
        }

        name = name.trim();
        specialty = specialty.trim();
        username = username.trim();

        if (doctorDAO.usernameExists(username)) {
            return null;
        }

        int id = doctorDAO.insert(
            name,
            specialty,
            username,
            password
        );

        if (id <= 0) {
            return null;
        }

        Doctor doctor = new Doctor(
            id,
            name,
            specialty,
            username,
            password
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
    public Doctor login(String username, String password) {

        if (isBlank(username) || isBlank(password)) {
            return null;
        }

        for (Doctor doctor : doctorList) {

            if (doctor.checkLogin(username.trim(), password)) {
                return doctor;
            }
        }

        return null;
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

    // Remove doctor from database and memory
    public boolean removeDoctor(int id) {

        Doctor doctor = searchDoctor(id);

        if (doctor == null) {
            return false;
        }

        // Check waiting appointments
        List<Appointments> appointments = appointmentDAO.getAll();

        if (appointments != null) {

            for (Appointments appointment : appointments) {

                if (appointment.getDoctorId() == id) {
                    System.out.println(
                        "Cannot delete doctor with waiting appointments."
                    );

                    return false;
                }
            }
        }

        // Prevent deletion if patients are still assigned
        if (!doctor.getAssignedPatientIds().isEmpty()) {

            System.out.println(
                "Cannot delete doctor with assigned patients."
            );

            return false;
        }

        if (!doctorDAO.delete(id)) {
            return false;
        }

        doctorList.remove(doctor);

        System.out.println("Doctor deleted successfully.");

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