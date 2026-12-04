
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

/**
 *
 * @author Mikeyks
 */
public class Patienttab extends JFrame implements ActionListener {

    private static final Font FONT = new Font("Arial", Font.BOLD, 14);

    private final JComboBox<String> patgender = new JComboBox<>(
        new String[]{"male", "female", "trans(male/female)"}
    );

    private final JComboBox<String> avaibdocs = new JComboBox<>();

    private final JComboBox<String> urgencyBox = new JComboBox<>(
        new String[]{"1 - Low", "2 - Medium", "3 - High", "4 - Critical"}
    );

    private final JTextField patientIdF = new JTextField();
    private final JTextField patnameF = new JTextField();
    private final JTextField patageF = new JTextField();
    private final JTextField apptschedF = new JTextField();

    private final JTextArea patillnessF = new JTextArea();
    private final JTextArea medhistF = new JTextArea();

    private final JButton btnBack = new JButton("Back");
    private final JButton btnAdd = new JButton("Book Appointment");
    private final JButton btnRegisterPatient = new JButton("Register Patient");
    private final JButton btnRemove = new JButton("Remove Appt.");
    private final JButton btnUpdateApptDate = new JButton("Update Appt. Date");
    private final JButton btnVerify = new JButton("Verify");
    private final JButton btnUpdate = new JButton("Update Patient");
    private final JButton btnSearch = new JButton("Find by Name");
    private final JButton btnDeletePatient = new JButton("Delete Patient Record");

    private final DefaultTableModel patres = new DefaultTableModel() {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JTable tab = new JTable(patres);
    private final JPanel panel = new JPanel(null);
    private final SystemDataStructures sds;
    private final List<Appointments> shown = new ArrayList<>();

    /**
     * Opens the Front Desk only for an authenticated ADMIN or STAFF account.
     * Doctor accounts are not allowed to register patients or book appointments.
     */
    public Patienttab(Doctor authenticatedUser) {
        this.sds = SystemDataStructures.getInstance();

        if (!canAccessFrontDesk(authenticatedUser)) {
            JOptionPane.showMessageDialog(
                    null,
                    "Access denied. Only Admin or Staff accounts can register patients and book appointments.",
                    "Front Desk Access Required",
                    JOptionPane.ERROR_MESSAGE
            );
            dispose();
            return;
        }

        setTitle("HOSPITAL MANAGEMENT APP");
        setSize(870, 520);

        panel.setBackground(new Color(153, 197, 144));
        setContentPane(panel);

        setIconImage(ResourceLoader.getLogoIcon()
                .getImage().getScaledInstance(
                    120, 120, java.awt.Image.SCALE_SMOOTH
                ));

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // ---------- title ----------

        JLabel title = new JLabel("Front Desk: Book Appointment");
        title.setFont(new Font("Arial", Font.PLAIN, 20));
        place(title, 10, 8, 410, 35);

        // ---------- patient information ----------

        label("Patient's Name:", 10, 52, 125);
        put(patnameF, 140, 52, 270, 24);

        label("Patient's Age:", 10, 87, 125);
        put(patageF, 140, 87, 270, 24);

        label("Patient's Gender:", 10, 122, 125);
        put(patgender, 140, 122, 270, 24);

        // ---------- appointment information ----------

        label("Patient ID:", 425, 14, 150);
        put(patientIdF, 580, 14, 140, 24);

        patientIdF.setToolTipText(
            "Returning patient: enter the ID and click Verify. Leave blank for a new patient."
        );

        place(btnVerify, 730, 12, 115, 28);

        label("See Doctor:", 425, 52, 150);
        put(avaibdocs, 580, 52, 265, 24);

        label("Urgency Level:", 425, 87, 150);
        put(urgencyBox, 580, 87, 265, 24);

        label("Appointment Date:", 425, 122, 150);
        put(apptschedF, 580, 122, 265, 24);

        apptschedF.setToolTipText(
            "Format: YYYY-MM-DD (e.g. 2026-12-20)"
        );

        patnameF.setToolTipText(
            "Type part of a name and click Find by Name to search registered patients."
        );

        // ---------- medical history and concern ----------

        label("Previous Medical History:", 10, 160, 410);
        put(new JScrollPane(medhistF), 10, 185, 410, 70);

        label("Appointment Concern / Illness:", 425, 160, 420);
        put(new JScrollPane(patillnessF), 425, 185, 420, 70);

        medhistF.setFont(FONT);
        patillnessF.setFont(FONT);

        // ---------- appointment table ----------

        for (String c : new String[]{
            "Appointment ID",
            "Patient ID",
            "Patient Name",
            "Age",
            "Gender",
            "Date",
            "Urgency",
            "Doctor",
            "Concern"
        }) {
            patres.addColumn(c);
        }

        tab.getTableHeader().setReorderingAllowed(false);
        tab.getTableHeader().setResizingAllowed(false);
        tab.getTableHeader().setBackground(Color.decode("#bdfdc5"));
        tab.getTableHeader().setForeground(Color.BLACK);

        place(new JScrollPane(tab), 10, 265, 835, 125);

        // ---------- bottom buttons ----------
        // Keep patient actions and appointment actions in separate,
        // centered rows. Every button uses the same size for a cleaner layout.
        JPanel patientActions = new JPanel(
            new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 10, 0)
        );
        patientActions.setOpaque(false);

        JPanel appointmentActions = new JPanel(
            new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 10, 0)
        );
        appointmentActions.setOpaque(false);

        JButton[] patientButtons = {
            btnSearch, btnUpdate, btnDeletePatient, btnRegisterPatient
        };
        JButton[] appointmentButtons = {
            btnAdd, btnRemove, btnUpdateApptDate, btnBack
        };

        for (JButton b : patientButtons) {
            b.setPreferredSize(new java.awt.Dimension(190, 36));
            patientActions.add(b);
        }

        for (JButton b : appointmentButtons) {
            b.setPreferredSize(new java.awt.Dimension(190, 36));
            appointmentActions.add(b);
        }

        place(patientActions, 10, 398, 835, 36);
        place(appointmentActions, 10, 441, 835, 36);

        for (JButton b : new JButton[]{
            btnAdd,
            btnRegisterPatient,
            btnRemove,
            btnBack,
            btnVerify,
            btnUpdate,
            btnSearch,
            btnDeletePatient,
            btnUpdateApptDate
        }) {
            styleButton(b);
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
        applyGreenButtonTheme();
        setVisible(true);
    }

    private static boolean canAccessFrontDesk(Doctor account) {
        if (account == null) {
            return false;
        }

        String role = account.getRole();
        return "ADMIN".equalsIgnoreCase(role)
                || "STAFF".equalsIgnoreCase(role);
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
        put(new JLabel(text), x, y, w, 24);
    }

    // Applies one consistent appearance to all buttons in this screen.
    private void styleButton(JButton button) {
        button.setFont(new Font("Arial", Font.BOLD, 12));
        button.setForeground(new Color(35, 49, 34));
        button.setBackground(new Color(242, 248, 239));
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(112, 145, 105), 1),
            BorderFactory.createEmptyBorder(5, 8, 5, 8)
        ));
        button.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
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

        patres.addRow(new Object[]{
            a.getAppointmentId(),
            a.getPatientId(),
            a.getPatientName(),
            a.getPatientAge(),
            a.getPatientGender(),
            a.getAppointmentDate(),
            a.getUrgencyLevel(),
            a.getDoctorName(),
            a.getConcern()
        });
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

    private Patient lookupPatient(String idText) {

        try {
            int id = Integer.parseInt(idText);

            if (sds.verifyPatientExists(id)) {
                return sds.findPatient(id);
            }

            msg(
                "No patient is registered with ID " + id +
                ".\nClear the ID field to register a new patient."
            );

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

        medhistF.setText(
            p.getMedicalHistory() == null
                ? ""
                : p.getMedicalHistory()
        );

        msg(
            "Patient verified: " + p.getName() +
            " (ID " + p.getId() + ").\n" +
            "The details were filled in for you."
        );
    }

    // ---------- search patient by name ----------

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

            patientIdF.setText(
                String.valueOf(found.get(0).getId())
            );

            verifyPatientId();

        } else {

            StringBuilder sb = new StringBuilder(
                "Matching patients:\n"
            );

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

    // ---------- register patient without booking an appointment ----------

    private void registerPatient() {

        JTextField nameField = new JTextField(22);
        JTextField ageField = new JTextField(22);
        JComboBox<String> genderField = new JComboBox<>(
            new String[]{"male", "female", "trans(male/female)"}
        );
        JTextArea historyField = new JTextArea(4, 22);
        historyField.setLineWrap(true);
        historyField.setWrapStyleWord(true);
        historyField.setFont(FONT);

        JPanel fields = new JPanel(new java.awt.GridLayout(3, 2, 8, 8));
        fields.add(new JLabel("Patient Name:"));
        fields.add(nameField);
        fields.add(new JLabel("Patient Age:"));
        fields.add(ageField);
        fields.add(new JLabel("Patient Gender:"));
        fields.add(genderField);

        JPanel historyPanel = new JPanel(new java.awt.BorderLayout(4, 4));
        historyPanel.add(
            new JLabel("Previous Medical History (optional):"),
            java.awt.BorderLayout.NORTH
        );
        historyPanel.add(
            new JScrollPane(historyField),
            java.awt.BorderLayout.CENTER
        );

        JPanel form = new JPanel(new java.awt.BorderLayout(8, 10));
        form.add(fields, java.awt.BorderLayout.NORTH);
        form.add(historyPanel, java.awt.BorderLayout.CENTER);
        form.setPreferredSize(new java.awt.Dimension(390, 225));

        int choice = JOptionPane.showConfirmDialog(
            this,
            form,
            "Register New Patient",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        );

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        String name = nameField.getText().trim();
        String ageText = ageField.getText().trim();
        String gender = (String) genderField.getSelectedItem();
        String medicalHistory = historyField.getText().trim();

        if (name.isEmpty()) {
            msg("Patient name cannot be empty.");
            nameField.requestFocusInWindow();
            return;
        }

        int age = parseAge(ageText);
        if (age == -1) {
            ageField.requestFocusInWindow();
            return;
        }

        int id = generatePatientId();

        Patient patient = new Patient(
            id,
            name,
            age,
            gender,
            medicalHistory
        );

        // Saves the patient to MySQL, the BST, and the hash table.
        if (!sds.addPatient(patient)) {
            msg(
                "Could not register the patient. Please check the database "
                + "connection and try again."
            );
            return;
        }

        // Fill the main screen so an appointment can be booked later if needed.
        patientIdF.setText(String.valueOf(patient.getId()));
        patnameF.setText(patient.getName());
        patageF.setText(String.valueOf(patient.getAge()));
        patgender.setSelectedItem(patient.getGender());
        medhistF.setText(patient.getMedicalHistory());
        patillnessF.setText("");
        apptschedF.setText("");

        msg(
            "Patient registered successfully!"
            + "\nPatient ID: " + patient.getId()
            + "\nNo appointment was created."
            + "\nYou can book an appointment later using this Patient ID."
        );
    }

    // Generates a patient ID that is not already present in the hash table.
    private int generatePatientId() {
        int id;
        do {
            id = (int) (Math.random() * 90000) + 10000;
        } while (sds.verifyPatientExists(id));
        return id;
    }

    // ---------- update patient ----------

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

        if (!sds.updatePatient(
            p.getId(),
            name,
            age,
            (String) patgender.getSelectedItem(),
            medhistF.getText().trim()
        )) {
            msg("Could not update the patient.");
            return;
        }

        loadAppointmentsIntoTable();

        msg("Patient " + p.getId() + " was updated.");
    }

    // ---------- delete patient ----------

    private void deletePatient() {

        String idText = patientIdF.getText().trim();

        if (idText.isEmpty()) {
            msg("Enter the Patient ID first.");
            return;
        }

        Patient patient = lookupPatient(idText);

        if (patient == null) {
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Are you sure you want to delete this patient?\n\n"
            + "Patient: " + patient.getName() + "\n"
            + "Patient ID: " + patient.getId(),
            "Confirm Patient Deletion",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        if (!sds.removePatient(patient.getId())) {
            msg(
                "Patient could not be deleted.\n"
                + "The patient may have appointment records "
                + "or the database operation may have failed."
            );
            return;
        }

        patientIdF.setText("");
        patnameF.setText("");
        patageF.setText("");
        medhistF.setText("");
        patillnessF.setText("");
        apptschedF.setText("");

        loadAppointmentsIntoTable();

        msg("Patient deleted successfully.");
    }

    // ---------- buttons ----------

    @Override
    public void actionPerformed(ActionEvent e) {

        Object s = e.getSource();

        if (s == btnBack) {

            HospitalSysApp menu = new HospitalSysApp();
            menu.setVisible(true);
            dispose();

        } else if (s == btnVerify) {

            verifyPatientId();

        } else if (s == btnSearch) {

            searchByName();

        } else if (s == btnUpdate) {

            updatePatient();

        } else if (s == btnRegisterPatient) {

            registerPatient();

        } else if (s == btnDeletePatient) {

            deletePatient();

        } else if (s == btnRemove) {

            removeSelected();

        } else if (s == btnAdd) {

            addAppointment();

        } else if (s == btnUpdateApptDate) {

            updateSelectedAppointmentDate();
        }
    }

    // ---------- update selected appointment date ----------

    private void updateSelectedAppointmentDate() {
        int selectedRow = tab.getSelectedRow();
        if (selectedRow == -1) {
            msg("Select a waiting appointment from the table first.");
            return;
        }

        int modelRow = tab.convertRowIndexToModel(selectedRow);
        if (modelRow < 0 || modelRow >= shown.size()) {
            msg("The selected appointment could not be found. Refresh the table and try again.");
            return;
        }

        Appointments selected = shown.get(modelRow);
        if (Appointments.STATUS_DONE.equalsIgnoreCase(selected.getStatus())) {
            msg("A completed appointment cannot be rescheduled.");
            return;
        }

        JTextField dateField = new JTextField(selected.getAppointmentDate(), 12);
        dateField.setToolTipText("Use YYYY-MM-DD format, for example 2026-12-20.");
        Object[] form = {
            "Appointment ID: " + selected.getAppointmentId(),
            "Patient: " + selected.getPatientName(),
            "Current date: " + selected.getAppointmentDate(),
            "New appointment date (YYYY-MM-DD):",
            dateField
        };

        int choice = JOptionPane.showConfirmDialog(
                this,
                form,
                "Update Appointment Date",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        String newDateText = dateField.getText().trim();
        final java.time.LocalDate newDate;
        try {
            newDate = java.time.LocalDate.parse(newDateText);
        } catch (java.time.format.DateTimeParseException ex) {
            msg("Invalid date. Please use YYYY-MM-DD format (for example, 2026-12-20).");
            dateField.requestFocusInWindow();
            return;
        }

        if (newDate.isBefore(java.time.LocalDate.now())) {
            msg("Appointment date cannot be in the past.");
            dateField.requestFocusInWindow();
            return;
        }

        boolean updated = AppointmentManager.getInstance().updateAppointmentDate(
                selected.getAppointmentId(),
                newDate.toString()
        );

        if (!updated) {
            msg("Could not update the appointment date. The appointment may no longer be waiting, or the database update failed.");
            return;
        }

        selected.setAppointmentDate(newDate.toString());
        loadAppointmentsIntoTable();
        msg("Appointment " + selected.getAppointmentId()
                + " date updated to " + newDate + ".");
    }

    // ---------- remove selected appointment ----------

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

        AppointmentManager mgr = AppointmentManager.getInstance();

        for (Appointments x : new ArrayList<>(mgr.getAllAppointments())) {

            if (x.getAppointmentId() == a.getAppointmentId()) {
                mgr.removeAppointment(x);
            }
        }

        shown.remove(row);
        patres.removeRow(row);
    }

    // ---------- add appointment ----------

    private void addAppointment() {

        String idText = patientIdF.getText().trim();

        String name = patnameF.getText().trim();
        String ageText = patageF.getText().trim();

        String gender = (String) patgender.getSelectedItem();

        String concern = patillnessF.getText().trim();
        String history = medhistF.getText().trim();

        String date = apptschedF.getText().trim();

        String doctor = (String) avaibdocs.getSelectedItem();
        String urgency = (String) urgencyBox.getSelectedItem();

        // Existing patient: retrieve saved details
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

            if (history.isEmpty() &&
                existing.getMedicalHistory() != null) {
                history = existing.getMedicalHistory();
            }
        }

        if (name.isEmpty() ||
            ageText.isEmpty() ||
            concern.isEmpty() ||
            date.isEmpty()) {

            msg("Please fill in all required fields.");
            return;
        }

        // Validate appointment date
        java.time.LocalDate parsedDate;

        try {
            parsedDate = java.time.LocalDate.parse(date);

        } catch (java.time.format.DateTimeParseException ex) {

            msg(
                "Date must be in YYYY-MM-DD format "
                + "(e.g. 2026-12-20)."
            );

            return;
        }

        if (parsedDate.isBefore(java.time.LocalDate.now())) {
            msg("Appointment date cannot be in the past.");
            return;
        }

        // Validate age
        int age = parseAge(ageText);

        if (age == -1) {
            return;
        }

        // Get selected doctor
        List<Doctor> doctors =
            DoctorManager.getInstance().getAllDoctors();

        int d = avaibdocs.getSelectedIndex();

        Doctor selected = (d >= 0 && d < doctors.size())
                ? doctors.get(d)
                : null;

        // Require doctor selection
        if (selected == null) {
            msg("Please select a doctor before booking an appointment.");
            avaibdocs.requestFocus();
            return;
        }

        // Register new patient if necessary
        Patient patient = existing;
        boolean newlyRegistered = false;

        if (patient == null) {

            int id = generatePatientId();

            patient = new Patient(
                id,
                name,
                age,
                gender,
                history
            );

            if (!sds.addPatient(patient)) {
                msg("Could not save the patient to the database.");
                return;
            }

            newlyRegistered = true;
        }

        Appointments appt = new Appointments(
            name,
            age,
            gender,
            String.valueOf(patient.getId()),
            doctor,
            selected.getSpecialty(),
            history,
            concern,
            date,
            urgency
        );

        // Save appointment to MySQL and data structures
        if (!sds.addAppointment(appt, patient, selected)) {

            if (newlyRegistered) {
                sds.removePatient(patient.getId());
            }

            msg("Failed to save the appointment to the MySQL database.");
            return;
        }

        shown.add(appt);
        addTableRow(appt);

        // Clear form after successful booking
        for (JTextComponent f : new JTextComponent[]{
            patientIdF,
            patnameF,
            patageF,
            patillnessF,
            medhistF,
            apptschedF
        }) {
            f.setText("");
        }

        msg(
            "Appointment saved for " + name +
            ".\nPatient ID: " + patient.getId() +
            (existing == null
                ? "\n(Use this ID for future visits.)"
                : "\n(Returning patient.)")
        );
    }

    // Applies the hospital's green theme directly to this screen's buttons.
    private void applyGreenButtonTheme() {
        styleGreenButtons(getContentPane());
    }

    // Styles buttons inside nested panels and scroll panes as well.
    private void styleGreenButtons(java.awt.Container container) {
        for (java.awt.Component component : container.getComponents()) {
            if (component instanceof javax.swing.JButton) {
                styleGreenButton((javax.swing.JButton) component);
            }
            if (component instanceof java.awt.Container) {
                styleGreenButtons((java.awt.Container) component);
            }
        }
    }

    private void styleGreenButton(final javax.swing.JButton button) {
        final java.awt.Color buttonGreen = new java.awt.Color(35, 111, 53);
        final java.awt.Color hoverGreen = new java.awt.Color(61, 144, 70);
        final java.awt.Color pressedGreen = new java.awt.Color(35, 91, 52);

        button.setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, 13));
        button.setForeground(java.awt.Color.WHITE);
        button.setBackground(buttonGreen);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(true);
        button.setOpaque(true);
        button.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 12, 7, 12));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));

        // Prevent duplicate mouse listeners if the style is applied more than once.
        if (Boolean.TRUE.equals(button.getClientProperty("greenButtonThemeApplied"))) {
            return;
        }
        button.putClientProperty("greenButtonThemeApplied", Boolean.TRUE);

        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                if (button.isEnabled()) {
                    button.setBackground(hoverGreen);
                }
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                button.setBackground(buttonGreen);
            }

            @Override
            public void mousePressed(java.awt.event.MouseEvent e) {
                if (button.isEnabled()) {
                    button.setBackground(pressedGreen);
                }
            }

            @Override
            public void mouseReleased(java.awt.event.MouseEvent e) {
                if (button.isEnabled()) {
                    button.setBackground(button.contains(e.getPoint())
                            ? hoverGreen : buttonGreen);
                }
            }
        });
    }

}
