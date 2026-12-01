package hospitalmanagementsystem.logic;

import hospitalmanagementsystem.dsa.PatientBST;
import hospitalmanagementsystem.dsa.SystemDataStructures;
import hospitalmanagementsystem.model.Patient;
import java.util.List;

// Thin layer over SystemDataStructures, so there is ONE BST and ONE hash table in the whole app
public class PatientManager {

    private final SystemDataStructures sds = SystemDataStructures.getInstance();

    // Add a patient (saves to the database, BST and hash table)
    public boolean addPatient(Patient patient) {
        return sds.addPatient(patient);
    }

    // Quick check whether a patient ID exists (custom hash table)
    public boolean patientExists(int id) {
        return sds.verifyPatientExists(id);
    }

    // Search for a patient by their ID (binary search tree)
    public Patient searchPatient(int id) {
        return sds.getPatientBST().search(id);
    }

    // Search patients by part of their name
    public List<Patient> searchByName(String keyword) {
        return sds.searchPatientsByName(keyword);
    }

    // All patients sorted by ID
    public List<Patient> getAllPatients() {
        return sds.getAllPatientsSorted();
    }

    // Update name, age, gender and medical history (database, BST and hash stay in sync)
    public boolean updatePatient(int id, String name, int age, String gender, String medicalHistory) {
        return sds.updatePatient(id, name, age, gender, medicalHistory);
    }

    // Remove a patient (blocked if the patient still has appointments)
    public boolean removePatient(int id) {
        return sds.removePatient(id);
    }

    // Kept for existing callers: status is only kept in memory
    public boolean updatePatientStatus(int id, String newStatus) {
        Patient patient = sds.findPatient(id);
        if (patient == null) {
            return false;
        }
        patient.setStatus(newStatus);
        return true;
    }

    // Get the shared tree if needed
    public PatientBST getPatientBST() {
        return sds.getPatientBST();
    }
}