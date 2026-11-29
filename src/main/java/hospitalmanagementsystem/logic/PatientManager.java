/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package hospitalmanagementsystem.logic;

import hospitalmanagementsystem.dsa.PatientBST;
import hospitalmanagementsystem.model.Patient;
import java.util.HashSet;
import java.util.Set;

public class PatientManager {

    private PatientBST patientBST;

    // HashSet of every patient ID in the BST, for O(1) duplicate checks
    private Set<Integer> patientIds;

    public PatientManager() {
        this.patientBST = new PatientBST();
        this.patientIds = new HashSet<>();
    }

    // Add a patient; returns false if the patient is null or the ID already exists
    public boolean addPatient(Patient patient) {
        if (patient == null) {
            System.out.println("Invalid patient, not added.");
            return false;
        }
        if (!patientIds.add(patient.getId())) {
            System.out.println("Patient with ID " + patient.getId() + " already exists, not added.");
            return false;
        }
        patientBST.insert(patient);
        System.out.println("Patient added successfully by the Patient Manager.");
        return true;
    }

    // Quick check whether a patient ID exists (O(1) with the HashSet)
    public boolean patientExists(int id) {
        return patientIds.contains(id);
    }

    // Search for a patient by their ID
    public Patient searchPatient(int id) {
        return patientBST.search(id);
    }

    // Remove a patient by ID
    public void removePatient(int id) {
        if (patientIds.remove(id)) {
            patientBST.remove(id);
            System.out.println("Patient with ID " + id + " has been discharged/removed.");
        } else {
            System.out.println("Patient with ID " + id + " not found.");
        }
    }

    // Update patient information (e.g., status or room)
    public boolean updatePatientStatus(int id, String newStatus) {
        Patient patient = patientBST.search(id);
        if (patient != null) {
            // Assuming Patient has a setStatus method
            patient.setStatus(newStatus);
            System.out.println("Patient ID " + id + " status updated to: " + newStatus);
            return true;
        }
        System.out.println("Patient not found for update.");
        return false;
    }

    // Get the underlying tree if needed
    public PatientBST getPatientBST() {
        return patientBST;
    }
}