package hospitalmanagementsystem.GUI;

import hospitalmanagementsystem.util.ResourceLoader;

import hospitalmanagementsystem.database.AppointmentDAO;
import hospitalmanagementsystem.dsa.SystemDataStructures;
import hospitalmanagementsystem.logic.AppointmentManager;
import hospitalmanagementsystem.logic.ReportManager;
import hospitalmanagementsystem.model.Appointments;
import hospitalmanagementsystem.model.Patient;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.List;
import javax.swing.*;
import static javax.swing.WindowConstants.EXIT_ON_CLOSE;
import javax.swing.table.DefaultTableModel;

/**
 *
 * @author Mikeyks
 */
public class Appointmenttab extends JFrame implements ActionListener {
    private JLabel txtTitle, searchLabel;
    private JTextField searchField;
    private JButton btnSearch, btnProcessNext, btnRefresh, btnBack, btnReports, btnUpdateDate;
    private DefaultTableModel model;
    private JTable table;
    private JPanel backgroundPanel;
    private ImageIcon image;
    
    private SystemDataStructures systemDataStructures;

    public Appointmenttab() {
        this(SystemDataStructures.getInstance());   // CHANGED: the shared instance, not a new empty one
    }

    public Appointmenttab(SystemDataStructures sharedDataStructures) {
        this.systemDataStructures = (sharedDataStructures != null) ? sharedDataStructures : SystemDataStructures.getInstance();

        setTitle("De Senta Ambroccio Hospital App - APPOINTMENTS");
        setSize(875, 520);
        setLayout(null);
        backgroundPanel = new JPanel() { 
        @Override
        protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        Color startColor = new Color(153, 197, 144); 
        Color endColor = new Color(218, 238, 214);  

        // Top-to-bottom gradient; use getWidth(), 0f for left-to-right
        GradientPaint gradient = new GradientPaint(
            0f, 0f, startColor,
            0f, getHeight(), endColor
        );

        g2d.setPaint(gradient);
        g2d.fillRect(0, 0, getWidth(), getHeight());
        g2d.dispose();
        }
    };  
        
        backgroundPanel.setLayout(null);
        backgroundPanel.setBackground(new Color(153, 197, 144));
        setContentPane(backgroundPanel);

        image = ResourceLoader.getLogoIcon();
        Image scaledImage = image.getImage().getScaledInstance(120, 120, Image.SCALE_SMOOTH);
        setIconImage(scaledImage);
        setVisible(true);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        this.setLocationRelativeTo(null);

        // --- TITLE ---
        txtTitle = new JLabel("Appointment Queue Management");
        txtTitle.setBounds(20, 15, 300, 30);
        txtTitle.setFont(new Font("Western", Font.BOLD, 18));
        add(txtTitle);

        // --- SEARCH BAR COMPONENTS (Restored & Aligned) ---
        searchLabel = new JLabel("Search:");
        searchLabel.setBounds(335, 18, 55, 25);
        searchLabel.setFont(new Font("Western", Font.BOLD, 13));
        add(searchLabel);

        searchField = new JTextField();
        searchField.setBounds(390, 18, 240, 25);
        searchField.setFont(new Font("Western", Font.PLAIN, 13));
        add(searchField);

        btnSearch = new JButton("Search");
        btnSearch.setBounds(635, 16, 90, 28);
        add(btnSearch);

       
        model = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        model.addColumn("Appt ID");
        model.addColumn("Patient ID");   // NEW: needed to look up a patient report
        model.addColumn("Patient Name");
        model.addColumn("Age");
        model.addColumn("Gender");
        model.addColumn("Doctor");
        model.addColumn("Specialty"); // shows the doctor's specialty for each appointment
        model.addColumn("Date");
        model.addColumn("Urgency");
        model.addColumn("Concern");

        table = new JTable(model);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setResizingAllowed(false);
        table.getTableHeader().setBackground(Color.decode("#bdfdc5"));
        table.getTableHeader().setForeground(Color.BLACK);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBounds(20, 60, 815, 340);
        add(scrollPane);

        // --- ACTION BUTTONS ---
        // NEW: opens the patient visit / treatment reports
        btnReports = new JButton("View Reports");
        btnReports.setBounds(20, 420, 150, 35);
        add(btnReports);

        btnUpdateDate = new JButton("Update Date");
        btnUpdateDate.setBounds(180, 420, 135, 35);
        add(btnUpdateDate);

        btnProcessNext = new JButton("Process Next Patient");
        btnProcessNext.setBounds(325, 420, 175, 35);
        add(btnProcessNext);

        btnRefresh = new JButton("Refresh Queue");
        btnRefresh.setBounds(510, 420, 135, 35);
        add(btnRefresh);

        btnBack = new JButton("Back");
        btnBack.setBounds(655, 420, 140, 35);
        add(btnBack);

        btnSearch.addActionListener(this);
        btnProcessNext.addActionListener(this);
        btnRefresh.addActionListener(this);
        btnBack.addActionListener(this);
        btnReports.addActionListener(this);
        btnUpdateDate.addActionListener(this);

        refreshTableData();
        applyGreenButtonTheme();
    }
    private Object[] buildRow(Appointments appt) {
        return new Object[]{
            appt.getAppointmentId(),
            appt.getPatientId(),
            appt.getPatientName(),
            appt.getPatientAge(),
            appt.getPatientGender(),
            appt.getDoctorName(),
            AppointmentDAO.resolveSpecialty(appt),
            appt.getAppointmentDate(),
            appt.getUrgencyLevel(),
            appt.getConcern()
        };
    }

    public void refreshTableData() {
        
        AppointmentManager.getInstance().loadFromDatabase();

        model.setRowCount(0); 

        
        List<Appointments> appointments = AppointmentManager.getInstance().getPriorityQueueAppointments();

        for (Appointments appt : appointments) {
            model.addRow(buildRow(appt));
        }
    }

    // NEW: shows the patient visit/treatment report or the hospital summary in a scrollable window
    private void showReports() {
        ReportManager reports = new ReportManager();

        String[] options = {"Patient report", "Hospital summary", "Cancel"};
        int choice = JOptionPane.showOptionDialog(this, "Which report do you want?", "Reports",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);

        String text;
        if (choice == 0) {
            String input = JOptionPane.showInputDialog(this, "Enter the Patient ID or the patient's name:");
            if (input == null || input.trim().isEmpty()) {
                return;
            }
            input = input.trim();

            int id;
            try {
                id = Integer.parseInt(input);                       // typed an ID
            } catch (NumberFormatException ex) {                    // typed a name: search the patient list
                List<Patient> found = systemDataStructures.searchPatientsByName(input);
                if (found.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "No registered patient matches \"" + input + "\".");
                    return;
                }
                if (found.size() > 1) {
                    StringBuilder sb = new StringBuilder("Several patients match. Enter the ID you want:\n");
                    for (Patient p : found) {
                        sb.append(p.getId()).append(" - ").append(p.getName()).append('\n');
                    }
                    JOptionPane.showMessageDialog(this, sb.toString());
                    return;
                }
                id = found.get(0).getId();
            }
            text = reports.patientReport(id);
        } else if (choice == 1) {
            text = reports.summaryReport();
        } else {
            return;
        }

        JTextArea area = new JTextArea(text, 22, 55);
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 13));
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Report", JOptionPane.PLAIN_MESSAGE);
    }

    /** Updates the selected WAITING appointment's date from the queue screen. */
    private void updateSelectedAppointmentDate() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this,
                    "Select a waiting appointment from the table first.",
                    "Update Appointment Date", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = table.convertRowIndexToModel(selectedRow);
        final int appointmentId;
        final String currentDate;
        try {
            appointmentId = Integer.parseInt(String.valueOf(model.getValueAt(modelRow, 0)));
            currentDate = String.valueOf(model.getValueAt(modelRow, 7));
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not read the selected appointment. Refresh the queue and try again.",
                    "Update Appointment Date", JOptionPane.ERROR_MESSAGE);
            return;
        }

        JTextField dateField = new JTextField(currentDate, 12);
        dateField.setToolTipText("Use YYYY-MM-DD, for example 2026-12-20.");
        Object[] form = {
            "Appointment ID: " + appointmentId,
            "Current date: " + currentDate,
            "New date (YYYY-MM-DD):",
            dateField
        };

        int choice = JOptionPane.showConfirmDialog(this, form,
                "Update Appointment Date", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        final java.time.LocalDate newDate;
        try {
            newDate = java.time.LocalDate.parse(dateField.getText().trim());
        } catch (java.time.format.DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this,
                    "Invalid date. Use YYYY-MM-DD (for example, 2026-12-20).",
                    "Invalid Date", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (newDate.isBefore(java.time.LocalDate.now())) {
            JOptionPane.showMessageDialog(this,
                    "Appointment date cannot be in the past.",
                    "Invalid Date", JOptionPane.WARNING_MESSAGE);
            return;
        }

        boolean updated = AppointmentManager.getInstance()
                .updateAppointmentDate(appointmentId, newDate.toString());
        if (!updated) {
            JOptionPane.showMessageDialog(this,
                    "The date was not updated. Check that the appointment is still WAITING and that MySQL is connected.",
                    "Update Failed", JOptionPane.ERROR_MESSAGE);
            return;
        }

        refreshTableData();
        JOptionPane.showMessageDialog(this,
                "Appointment " + appointmentId + " was rescheduled to " + newDate + ".",
                "Date Updated", JOptionPane.INFORMATION_MESSAGE);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == btnBack) {
            HospitalSysApp menu = new HospitalSysApp();
            this.setVisible(false);
            menu.setVisible(true);
        } 
        else if (e.getSource() == btnReports) {
            showReports();
        }
        else if (e.getSource() == btnUpdateDate) {
            updateSelectedAppointmentDate();
        }
        else if (e.getSource() == btnRefresh) {
            searchField.setText("");
            refreshTableData();
            JOptionPane.showMessageDialog(this, "Appointment queue refreshed.");
        } 
        else if (e.getSource() == btnSearch) {
            String keyword = searchField.getText().trim().toLowerCase();
            if (keyword.isEmpty()) {
                refreshTableData();
                return;
            }

            model.setRowCount(0);
            List<Appointments> appointments = AppointmentManager.getInstance().getPriorityQueueAppointments();
            boolean found = false;

            for (Appointments appt : appointments) {
                if (appt.getPatientName().toLowerCase().contains(keyword) ||
                    String.valueOf(appt.getAppointmentId()).contains(keyword) ||
                    appt.getDoctorName().toLowerCase().contains(keyword) ||
                    AppointmentDAO.resolveSpecialty(appt).toLowerCase().contains(keyword) || // search also matches the specialty
                    appt.getUrgencyLevel().toLowerCase().contains(keyword)) {
                    
                    model.addRow(buildRow(appt));
                    found = true;
                }
            }

            if (!found) {
                JOptionPane.showMessageDialog(this, "No matching appointments found.", "Search Result", JOptionPane.INFORMATION_MESSAGE);
            }
        }
        else if (e.getSource() == btnProcessNext) {
            AppointmentManager mgr = AppointmentManager.getInstance();
            Appointments next = mgr.peekNextUrgentAppointment();

            if (next == null) {
                JOptionPane.showMessageDialog(this, "No patients in queue.");
                return;
            }

            // Ask for the treatment first; Cancel keeps the patient in the queue
            String treatment = JOptionPane.showInputDialog(this,
                "Next patient: " + next.getPatientName()
                + "\nUrgency: " + next.getUrgencyLevel()
                + "\nDoctor: " + next.getDoctorName()
                + "\n\nTreatment / diagnosis notes:",
                "Process Next Patient",
                JOptionPane.QUESTION_MESSAGE);

            if (treatment == null) {
                return;
            }

            String treatmentNotes = treatment.trim();
            if (treatmentNotes.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Please enter the treatment / diagnosis notes. The visit was not completed.",
                        "Treatment Notes Required",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }

            // Saves the treatment and marks the visit DONE in MySQL (the row is kept as history)
            if (mgr.completeAppointment(next.getAppointmentId(), treatmentNotes)) {
                refreshTableData();
                JOptionPane.showMessageDialog(this, "Visit completed and saved to the patient's history.");
            } else {
                JOptionPane.showMessageDialog(this, "Could not save the treatment to the database.");
            }
        }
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