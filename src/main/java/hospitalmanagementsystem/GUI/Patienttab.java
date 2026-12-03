package hospitalmanagementsystem.GUI;

import hospitalmanagementsystem.util.ResourceLoader;

import hospitalmanagementsystem.database.AppointmentDAO;
import hospitalmanagementsystem.dsa.SystemDataStructures;
import hospitalmanagementsystem.logic.AppointmentManager;
import hospitalmanagementsystem.logic.DoctorManager;
import hospitalmanagementsystem.model.Appointments;
import hospitalmanagementsystem.model.Doctor;
import hospitalmanagementsystem.model.Patient;
import java.awt.Color;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.JTextComponent;

public class Patienttab extends JFrame implements ActionListener {
    private static final Font FONT = new Font("Arial", Font.BOLD, 14);

    private final JComboBox<String> patgender = new JComboBox<>(new String[]{"male", "female", "trans(male/female)"});
    private final JComboBox<String> avaibdocs = new JComboBox<>();
    private final JComboBox<String> urgencyBox = new JComboBox<>(new String[]{"1 - Low", "2 - Medium", "3 - High", "4 - Critical"});
    private final JTextField patientIdF = new JTextField(), patnameF = new JTextField(),
            patageF = new JTextField(), apptschedF = new JTextField();
    private final JTextArea patillnessF = new JTextArea(), medhistF = new JTextArea();
    private final JButton btnBack = new JButton("Back"), btnAdd = new JButton("Add"),
            btnRemove = new JButton("Remove"), btnVerify = new JButton("Verify"),
            btnUpdate = new JButton("Update Patient"), btnSearch = new JButton("Find by Name");
    private final DefaultTableModel patres = new DefaultTableModel() {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tab = new JTable(patres);
    private final JPanel panel = new JPanel(null);
    private final SystemDataStructures sds;
    private final List<Appointments> shown = new ArrayList<>(); // same order as the table rows

    public Patienttab() {
        this(SystemDataStructures.getInstance());
    }

    public Patienttab(SystemDataStructures shared) {
        sds = (shared != null) ? shared : SystemDataStructures.getInstance();

        setTitle("HOSPITAL MANAGEMENT APP");
        setSize(870, 520);
        panel.setBackground(new Color(153, 197, 144));
        setContentPane(panel);
        setIconImage(ResourceLoader.getLogoIcon()
                .getImage().getScaledInstance(120, 120, java.awt.Image.SCALE_SMOOTH));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JLabel title = new JLabel("Front Desk: Book Appointment");
        title.setFont(new Font("Arial", Font.PLAIN, 20));
        place(title, 10, 5, 385, 50);

        label("Patient ID:", 400, 5, 135);          put(patientIdF, 540, 20, 150, 20);
        patientIdF.setToolTipText("Returning patient: enter the ID and click Verify. Leave blank for a new patient.");
        place(btnVerify, 700, 18, 110, 24);

        label("Patient's Name:", 10, 40, 125);      put(patnameF, 140, 55, 230, 20);
        label("Patient's Age:", 10, 75, 125);       put(patageF, 140, 90, 230, 20);
        label("Patient's Gender:", 10, 110, 125);   put(patgender, 140, 125, 230, 20);
        label("See Doctor:", 400, 40, 135);         put(avaibdocs, 540, 55, 270, 20);
        label("Urgency Level:", 400, 75, 135);      put(urgencyBox, 540, 90, 270, 20);
        label("Appointment Date:", 400, 110, 135);  put(apptschedF, 540, 125, 270, 20);
        apptschedF.setToolTipText("Format: YYYY-MM-DD (e.g. 2026-12-20)");
        patnameF.setToolTipText("Type part of a name and click Find by Name to search registered patients.");

        label("Previous Medical History:", 10, 155, 220);
        put(new JScrollPane(medhistF), 10, 195, 380, 60);
        label("Patient Concern / Illness:", 410, 155, 220);
        put(new JScrollPane(patillnessF), 410, 195, 400, 60);
        medhistF.setFont(FONT);
        patillnessF.setFont(FONT);

        for (String c : new String[]{"Patient ID", "Patient Name", "Age", "Gender", "Date", "Urgency", "Doctor", "Concern"}) {
            patres.addColumn(c);
        }
        tab.getTableHeader().setReorderingAllowed(false);
        tab.getTableHeader().setResizingAllowed(false);
        tab.getTableHeader().setBackground(Color.decode("#bdfdc5"));
        tab.getTableHeader().setForeground(Color.BLACK);
        place(new JScrollPane(tab), 10, 275, 810, 130);

        place(btnSearch, 10, 420, 140, 40);
        place(btnUpdate, 160, 420, 140, 40);
        place(btnAdd, 500, 420, 100, 40);
        place(btnRemove, 610, 420, 100, 40);
        place(btnBack, 720, 420, 100, 40);
        for (JButton b : new JButton[]{btnAdd, btnRemove, btnBack, btnVerify, btnUpdate, btnSearch}) {
            b.addActionListener(this);
        }

        loadDoctorsIntoComboBox();
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowActivated(WindowEvent e) {
                loadDoctorsIntoComboBox();
            }
        });

        loadAppointmentsIntoTable();
        setVisible(true);
    }

    // ---------- layout helpers ----------
    private void place(JComponent c, int x, int y, int w, int h) {
        c.setBounds(x, y, w, h);
        panel.add(c);
    }

    private void put(JComponent c, int x, int y, int w, int h) {
        c.setFont(FONT);
        place(c, x, y, w, h);
    }

    private void label(String text, int x, int y, int w) {
        put(new JLabel(text), x, y, w, 50);
    }

    private void msg(String text) {
        JOptionPane.showMessageDialog(this, text);
    }

    // ---------- table and doctor list ----------
    private void loadAppointmentsIntoTable() {
        patres.setRowCount(0);
        shown.clear();
        for (Appointments a : new AppointmentDAO().getAll()) {
            shown.add(a);
            addTableRow(a);
        }
    }

    private void addTableRow(Appointments a) {
        patres.addRow(new Object[]{a.getPatientId(), a.getPatientName(), a.getPatientAge(),
            a.getPatientGender(), a.getAppointmentDate(), a.getUrgencyLevel(), a.getDoctorName(),
            a.getConcern()});
    }

    private void loadDoctorsIntoComboBox() {
        Object previous = avaibdocs.getSelectedItem();
        avaibdocs.removeAllItems();
        for (Doctor doc : DoctorManager.getInstance().getAllDoctors()) {
            avaibdocs.addItem(doc.toString());
        }
        if (previous != null) {
            avaibdocs.setSelectedItem(previous);
        }
    }

    // ---------- validation ----------
    // Returns the age, or -1 (after showing a message) if it is not a number from 1 to 120
    private int parseAge(String ageText) {
        try {
            int age = Integer.parseInt(ageText);
            if (age >= 1 && age <= 120) {
                return age;
            }
            msg("Patient Age must be between 1 and 120.");
        } catch (NumberFormatException ex) {
            msg("Patient Age must be a valid number.");
        }
        return -1;
    }

    // ---------- patient ID verification (hash table) ----------
    // Parses and verifies the typed ID; shows a message and returns null if it fails
    private Patient lookupPatient(String idText) {
        try {
            int id = Integer.parseInt(idText);
            if (sds.verifyPatientExists(id)) {
                return sds.findPatient(id);
            }
            msg("No patient is registered with ID " + id + ".\nClear the ID field to register a new patient.");
        } catch (NumberFormatException ex) {
            msg("Patient ID must be a number.");
        }
        return null;
    }

    private void verifyPatientId() {
        String idText = patientIdF.getText().trim();
        if (idText.isEmpty()) {
            msg("Enter a Patient ID to verify.");
            return;
        }
        Patient p = lookupPatient(idText);
        if (p == null) {
            return;
        }
        patnameF.setText(p.getName());
        patageF.setText(String.valueOf(p.getAge()));
        if (p.getGender() != null) {
            patgender.setSelectedItem(p.getGender());
        }
        medhistF.setText(p.getMedicalHistory() == null ? "" : p.getMedicalHistory());
        msg("Patient verified: " + p.getName() + " (ID " + p.getId() + ").\nThe details were filled in for you.");
    }

    // Search registered patients by part of their name
private void searchByName() {

    String name = patnameF.getText().trim();

    if (name.isEmpty()) {
        msg("Please enter the patient's name first.");
        patnameF.requestFocus();
        return;
    }

    List<Patient> found = sds.searchPatientsByName(name);

    if (found.isEmpty()) {
        msg("No registered patient matches that name.");

    } else if (found.size() == 1) {

        patientIdF.setText(String.valueOf(found.get(0).getId()));
        verifyPatientId();

    } else {

        StringBuilder sb = new StringBuilder("Matching patients:\n");

        for (Patient p : found) {
            sb.append(p.getId())
              .append(" - ")
              .append(p.getName())
              .append(" (age ")
              .append(p.getAge())
              .append(")\n");
        }

        sb.append("\nType the ID you want and click Verify.");

        msg(sb.toString());
    }
}

    // NEW: save changed name / age / gender / history of a registered patient
    private void updatePatient() {
        String idText = patientIdF.getText().trim();
        if (idText.isEmpty()) {
            msg("Enter the Patient ID of the patient to update.");
            return;
        }
        Patient p = lookupPatient(idText);
        if (p == null) {
            return;
        }
        String name = patnameF.getText().trim();
        if (name.isEmpty()) {
            msg("Patient name cannot be empty.");
            return;
        }
        int age = parseAge(patageF.getText().trim());
        if (age == -1) {
            return;
        }
        if (!sds.updatePatient(p.getId(), name, age, (String) patgender.getSelectedItem(), medhistF.getText().trim())) {
            msg("Could not update the patient.");
            return;
        }
        loadAppointmentsIntoTable();   // rows now show the new details
        msg("Patient " + p.getId() + " was updated.");
    }

    // ---------- buttons ----------
    @Override
    public void actionPerformed(ActionEvent e) {
        Object s = e.getSource();
        if (s == btnBack) {
            new HospitalSysApp().setVisible(true);
            dispose();                         // CHANGED: close this window instead of only hiding it
        } else if (s == btnVerify) {
            verifyPatientId();
        } else if (s == btnSearch) {
            searchByName();
        } else if (s == btnUpdate) {
            updatePatient();
        } else if (s == btnRemove) {
            removeSelected();
        } else if (s == btnAdd) {
            addAppointment();
        }
    }

    // CHANGED: SystemDataStructures deletes it from the database, the heap, its list and the patient
    private void removeSelected() {
        int row = tab.getSelectedRow();
        if (row == -1) {
            msg("Select an appointment to remove.");
            return;
        }
        Appointments a = shown.get(row);
        if (!sds.removeAppointment(a)) {
            msg("Could not remove the appointment from the database.");
            return;
        }
        // also drop it from the queue used by the Appointments tab
        AppointmentManager mgr = AppointmentManager.getInstance();
        for (Appointments x : new ArrayList<>(mgr.getAllAppointments())) {
            if (x.getAppointmentId() == a.getAppointmentId()) {
                mgr.removeAppointment(x);
            }
        }
        shown.remove(row);
        patres.removeRow(row);
    }

    private void addAppointment() {
        String idText = patientIdF.getText().trim();
        String name = patnameF.getText().trim(), ageText = patageF.getText().trim();
        String gender = (String) patgender.getSelectedItem();
        String concern = patillnessF.getText().trim(), history = medhistF.getText().trim();
        String date = apptschedF.getText().trim();
        String doctor = (String) avaibdocs.getSelectedItem();
        String urgency = (String) urgencyBox.getSelectedItem();

        // A typed Patient ID: use the saved patient's details (hash lookup)
        Patient existing = null;
        if (!idText.isEmpty()) {
            existing = lookupPatient(idText);
            if (existing == null) {
                return;
            }
            name = existing.getName();
            ageText = String.valueOf(existing.getAge());
            if (existing.getGender() != null) {
                gender = existing.getGender();
            }
            if (history.isEmpty() && existing.getMedicalHistory() != null) {
                history = existing.getMedicalHistory();
            }
        }

        if (name.isEmpty() || ageText.isEmpty() || concern.isEmpty() || date.isEmpty()) {
            msg("Please fill in all required fields.");
            return;
        }

        // CHANGED: the date must be valid AND not in the past
        java.time.LocalDate parsedDate;
        try {
            parsedDate = java.time.LocalDate.parse(date);
        } catch (java.time.format.DateTimeParseException ex) {
            msg("Date must be in YYYY-MM-DD format (e.g. 2026-12-20).");
            return;
        }
        if (parsedDate.isBefore(java.time.LocalDate.now())) {
            msg("Appointment date cannot be in the past.");
            return;
        }

        // CHANGED: age must be 1 to 120
        int age = parseAge(ageText);
        if (age == -1) {
            return;
        }

        // The doctor chosen in the dropdown (same order as DoctorManager's list)
        List<Doctor> doctors = DoctorManager.getInstance().getAllDoctors();
        int d = avaibdocs.getSelectedIndex();
        Doctor selected = (d >= 0 && d < doctors.size()) ? doctors.get(d) : null;

        // New patient: pick an ID that is not used yet (hash lookup) and register them
        Patient patient = existing;
        boolean newlyRegistered = false;
        if (patient == null) {
            int id;
            do {
                id = (int) (Math.random() * 90000) + 10000;
            } while (sds.verifyPatientExists(id));
            patient = new Patient(id, name, age, gender, history);
            if (!sds.addPatient(patient)) {
                msg("Could not save the patient to the database.");
                return;
            }
            newlyRegistered = true;
        }

        Appointments appt = new Appointments(name, age, gender, String.valueOf(patient.getId()),
                (doctor == null) ? "Not selected" : doctor,
                (selected == null) ? "" : selected.getSpecialty(),
                history, concern, date, urgency);

        // Saves to MySQL (with the doctor's ID), adds to the queue, links the patient, assigns the doctor
        if (!sds.addAppointment(appt, patient, selected)) {
            // Avoid leaving an unused patient record behind when a brand-new
            // patient's first appointment could not be saved.
            if (newlyRegistered) {
                sds.removePatient(patient.getId());
            }
            msg("Failed to save the appointment to the MySQL database.");
            return;
        }

        shown.add(appt);
        addTableRow(appt);
        for (JTextComponent f : new JTextComponent[]{patientIdF, patnameF, patageF, patillnessF, medhistF, apptschedF}) {
            f.setText("");
        }
        msg("Appointment saved for " + name + ".\nPatient ID: " + patient.getId()
                + (existing == null ? "\n(Use this ID for future visits.)" : "\n(Returning patient.)"));
    }
}