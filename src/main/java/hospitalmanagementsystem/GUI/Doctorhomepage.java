/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package hospitalmanagementsystem.GUI;

import hospitalmanagementsystem.util.ResourceLoader;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
// Doctor model, used to show the logged-in doctor's details
import hospitalmanagementsystem.model.Doctor;
// Appointment model and manager, used to list the appointments booked under this doctor
import hospitalmanagementsystem.logic.AppointmentManager;
import hospitalmanagementsystem.logic.ReportManager;
import hospitalmanagementsystem.model.Appointments;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import static javax.swing.WindowConstants.EXIT_ON_CLOSE;

/**
 *
 * @author Mikeyks
 */
public class Doctorhomepage extends JFrame implements ActionListener {
    private JLabel docname, docspec, patientlist, DocID, Src;
    private DefaultTableModel patientsched;
    private JTable tab;
    private JButton btnSearch, btnBack, btnComplete, btnHistory;
    private JTextField SrcField;
    private JPanel backgroundPanel;
    private ImageIcon image;
    // The doctor who logged in, kept so the table only shows this doctor's appointments (null shows every appointment)
    private Doctor doctor;

    // Opens the home page without a doctor, so the placeholder texts stay on the labels
    Doctorhomepage() {
        this(null);
    }

    // Opens the home page for the doctor who logged in
    Doctorhomepage(Doctor doctor) {
        this.doctor = doctor;
        setTitle("De Senta Ambroccio Hospital App - DOCTOR");
        setSize(870, 500);
        setLayout(null);
        setVisible(true);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        backgroundPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

                Color startColor = new Color(153, 197, 144);
                Color endColor = new Color(218, 238, 214);

                // Top-to-bottom gradient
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
        this.setLocationRelativeTo(null);

        // ---------- header ----------
        docname = new JLabel("Welcome, Dr. [name]");
        docname.setBounds(30, 18, 560, 40);
        docname.setFont(new Font("Arial", Font.BOLD, 28));
        docname.setForeground(new Color(35, 60, 35));
        add(docname);

        docspec = new JLabel("[doc specialty]");
        docspec.setBounds(30, 58, 400, 25);
        docspec.setFont(new Font("Arial", Font.PLAIN, 17));
        docspec.setForeground(new Color(55, 80, 55));
        add(docspec);

        DocID = new JLabel("ID number: ");
        DocID.setBounds(650, 25, 175, 25);
        DocID.setHorizontalAlignment(SwingConstants.RIGHT);
        DocID.setFont(new Font("Arial", Font.BOLD, 16));
        DocID.setForeground(new Color(35, 60, 35));
        add(DocID);

        // Replaces the placeholder texts with the logged-in doctor's name, specialty and ID
        if (doctor != null) {
            docname.setText("Welcome, Dr. " + doctor.getName());
            docspec.setText(doctor.getSpecialty() + " Department");
            DocID.setText("ID number: " + doctor.getId());
        }

        // ---------- search row ----------
        Src = new JLabel("Search:");
        Src.setBounds(30, 100, 70, 30);
        Src.setFont(new Font("Arial", Font.BOLD, 15));
        add(Src);

        SrcField = new JTextField();
        SrcField.setBounds(100, 100, 280, 30);
        SrcField.setFont(new Font("Arial", Font.PLAIN, 14));
        SrcField.setToolTipText("Search by patient name, patient ID, date, urgency or concern");
        add(SrcField);

        btnSearch = new JButton("Search");
        btnSearch.setBounds(390, 98, 100, 34);
        add(btnSearch);

        patientlist = new JLabel("Current appointments");
        patientlist.setBounds(30, 140, 400, 25);
        patientlist.setFont(new Font("Arial", Font.BOLD, 16));
        add(patientlist);

        // ---------- table ----------
        patientsched = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        patientsched.addColumn("Appt ID");
        patientsched.addColumn("Patient Name");
        patientsched.addColumn("Age");
        patientsched.addColumn("Appointment Date");
        patientsched.addColumn("Urgency");
        patientsched.addColumn("Concern");
        patientsched.addColumn("Patient ID");

        tab = new JTable(patientsched);
        tab.setRowHeight(26);
        tab.setFont(new Font("Arial", Font.PLAIN, 13));
        tab.setGridColor(new Color(200, 220, 196));
        tab.setSelectionBackground(new Color(168, 214, 160));
        tab.setSelectionForeground(Color.BLACK);
        tab.getTableHeader().setReorderingAllowed(false);
        tab.getTableHeader().setResizingAllowed(false);
        tab.getTableHeader().setBackground(Color.decode("#bdfdc5"));
        tab.getTableHeader().setForeground(Color.BLACK);
        tab.getTableHeader().setFont(new Font("Arial", Font.BOLD, 13));
        tab.getTableHeader().setPreferredSize(new java.awt.Dimension(0, 28));

        // Alternating row colours; high urgency shown in colour
        tab.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                    boolean focused, int row, int col) {
                Component c = super.getTableCellRendererComponent(t, value, selected, focused, row, col);
                if (!selected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(238, 248, 236));
                }
                c.setForeground(Color.BLACK);
                if (col == 4 && value != null) {                    // Urgency column
                    String urgency = value.toString();
                    if (urgency.startsWith("4")) {
                        c.setForeground(new Color(180, 0, 0));
                    } else if (urgency.startsWith("3")) {
                        c.setForeground(new Color(200, 100, 0));
                    }
                }
                return c;
            }
        });

        int[] widths = {60, 150, 50, 120, 100, 235, 80};
        for (int i = 0; i < widths.length; i++) {
            tab.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        JScrollPane scroll = new JScrollPane(tab);
        scroll.setBounds(30, 170, 795, 225);
        scroll.getViewport().setBackground(new Color(238, 248, 236));
        add(scroll);

        // ---------- bottom button ----------
        // NEW: complete the selected visit with treatment notes (saved as the patient's treatment history)
        btnComplete = new JButton("Complete Visit");
        btnComplete.setBounds(30, 405, 150, 35);
        add(btnComplete);

        // NEW: shows the selected patient's visit and treatment report
        btnHistory = new JButton("Patient History");
        btnHistory.setBounds(190, 405, 150, 35);
        add(btnHistory);

        btnBack = new JButton("Back");
        btnBack.setBounds(725, 405, 100, 35);
        add(btnBack);

        btnBack.addActionListener(this);
        btnSearch.addActionListener(this);
        btnComplete.addActionListener(this);
        btnHistory.addActionListener(this);
        getRootPane().setDefaultButton(btnSearch);   // Enter key searches

        // Fills the table with this doctor's appointments when the page opens
        showAppointments("");
    }

    private static String nz(String s) {
        return (s == null) ? "" : s;
    }

    // Loads the saved appointments from MySQL, then fills the table with this doctor's appointments (most urgent first)
    // whose patient name, Patient ID, urgency or concern contains the keyword; an empty keyword shows all of them.
    // Returns how many rows were shown
    private int showAppointments(String keyword) {
        AppointmentManager manager = AppointmentManager.getInstance();
        manager.loadFromDatabase();

        patientsched.setRowCount(0); // Clear current table rows

        List<Appointments> appointments;
        if (doctor != null) {
            appointments = manager.getAppointmentsForDoctor(doctor.getName());
        } else {
            appointments = manager.getPriorityQueueAppointments();
        }

        String key = keyword.trim().toLowerCase();
        int shown = 0;
        for (Appointments appt : appointments) {
            String patientId = String.valueOf(appt.getPatientId());
            boolean matches = key.isEmpty()
                    || nz(appt.getPatientName()).toLowerCase().contains(key)
                    || patientId.toLowerCase().contains(key)
                    || nz(appt.getUrgencyLevel()).toLowerCase().contains(key)
                    || nz(appt.getAppointmentDate()).toLowerCase().contains(key)
                    || nz(appt.getConcern()).toLowerCase().contains(key);
            if (matches) {
                patientsched.addRow(new Object[]{
                    appt.getAppointmentId(),
                    appt.getPatientName(),
                    appt.getPatientAge(),
                    appt.getAppointmentDate(),
                    appt.getUrgencyLevel(),
                    appt.getConcern(),
                    patientId
                });
                shown++;
            }
        }
        // the heading shows whether the list is filtered, so a search is visible even with few rows
        if (key.isEmpty()) {
            patientlist.setText("Current appointments (" + shown + ")");
        } else {
            patientlist.setText("Search results for \"" + keyword.trim() + "\" (" + shown + ")");
        }
        return shown;
    }

    // NEW: finishes the selected appointment. The notes are saved as the treatment and the visit is marked DONE
    private void completeSelected() {
        int row = tab.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Select an appointment in the table first.");
            return;
        }
        int appointmentId = Integer.parseInt(String.valueOf(patientsched.getValueAt(row, 0)));
        String patientName = String.valueOf(patientsched.getValueAt(row, 1));

        JTextArea notes = new JTextArea(5, 30);
        notes.setLineWrap(true);
        notes.setWrapStyleWord(true);
        Object[] form = {"Treatment / diagnosis notes for " + patientName + ":", new JScrollPane(notes)};
        int choice = JOptionPane.showConfirmDialog(this, form, "Complete Visit",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }
        String text = notes.getText().trim();
        if (text.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter the treatment notes.");
            return;
        }
        if (AppointmentManager.getInstance().completeAppointment(appointmentId, text)) {
            showAppointments(SrcField.getText());
            JOptionPane.showMessageDialog(this, "Visit completed and saved to the patient's history.");
        } else {
            JOptionPane.showMessageDialog(this, "Could not save the treatment to the database.");
        }
    }

    // NEW: shows the visit and treatment report of the patient in the selected row
    private void showHistory() {
        int row = tab.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Select an appointment in the table first.");
            return;
        }
        int patientId;
        try {
            patientId = Integer.parseInt(String.valueOf(patientsched.getValueAt(row, 6)));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "This appointment has no valid Patient ID.");
            return;
        }
        JTextArea area = new JTextArea(new ReportManager().patientReport(patientId), 22, 55);
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 13));
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Patient History", JOptionPane.PLAIN_MESSAGE);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == btnBack) {
            hospitalmanagementsystem.GUI.HospitalSysApp menu = new hospitalmanagementsystem.GUI.HospitalSysApp();
            this.setVisible(false);
            menu.setVisible(true);
        }

        if (e.getSource() == btnComplete) {
            completeSelected();
        }

        if (e.getSource() == btnHistory) {
            showHistory();
        }

        if (e.getSource() == btnSearch) {
            // Filters this doctor's appointments by the text in the search box and tells the user when nothing matches
            String keyword = SrcField.getText().trim();
            int shown = showAppointments(keyword);
            if (shown == 0 && !keyword.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No matching appointments found.", "Search Result", JOptionPane.INFORMATION_MESSAGE);
            }
        }
    }
}
