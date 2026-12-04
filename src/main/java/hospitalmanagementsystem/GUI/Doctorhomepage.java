package hospitalmanagementsystem.GUI;

import hospitalmanagementsystem.util.ResourceLoader;
import hospitalmanagementsystem.model.Doctor;
import hospitalmanagementsystem.logic.AppointmentManager;
import hospitalmanagementsystem.logic.ReportManager;
import hospitalmanagementsystem.model.Appointments;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.geom.Ellipse2D;
import java.awt.Image;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import static javax.swing.WindowConstants.EXIT_ON_CLOSE;

/**
 * Doctor dashboard showing the logged-in doctor's details and appointments.
 *
 * @author Mikeyks
 */
public class Doctorhomepage extends JFrame implements ActionListener {

    private JLabel patientlist, Src;
    private DefaultTableModel patientsched;
    private JTable tab;
    private JButton btnSearch, btnBack, btnComplete, btnHistory;
    private JTextField SrcField;
    private JPanel backgroundPanel;
    private ImageIcon image;

    // The logged-in doctor. The appointment list is filtered to this doctor.
    private Doctor doctor;

    // Opens the page without a doctor (kept for existing callers).
    Doctorhomepage() {
        this(null);
    }

    // Opens the page for the doctor who successfully logged in.
    Doctorhomepage(Doctor doctor) {
        this.doctor = doctor;

        setTitle("De Senta Ambroccio Hospital App - DOCTOR");
        setSize(870, 500);
        setLayout(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        backgroundPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(
                        RenderingHints.KEY_RENDERING,
                        RenderingHints.VALUE_RENDER_QUALITY
                );

                GradientPaint gradient = new GradientPaint(
                        0f, 0f, new Color(183, 218, 183),
                        0f, getHeight(), new Color(226, 242, 220)
                );
                g2d.setPaint(gradient);
                g2d.fillRect(0, 0, getWidth(), getHeight());

                // White content card, similar to the panels on the main menu.
                g2d.setColor(new Color(255, 255, 255));
                g2d.fillRoundRect(20, 128, 815, 328, 8, 8);
                g2d.setColor(new Color(190, 213, 190));
                g2d.drawRoundRect(20, 128, 815, 328, 8, 8);
                g2d.dispose();
            }
        };
        backgroundPanel.setLayout(null);
        setContentPane(backgroundPanel);

        image = ResourceLoader.getLogoIcon();
        if (image != null && image.getImage() != null) {
            Image scaledImage = image.getImage().getScaledInstance(
                    120, 120, Image.SCALE_SMOOTH
            );
            setIconImage(scaledImage);
        }

        // ---------- doctor welcome banner ----------
        String name = doctor == null ? "Doctor" : safe(doctor.getName());
        String specialty = doctor == null ? "Doctor" : safe(doctor.getSpecialty());
        boolean adminAccount = doctor != null
                && "ADMIN".equalsIgnoreCase(doctor.getRole());
        // Admin accounts do not have a Doctor ID displayed in the welcome banner.
        String doctorId = adminAccount ? ""
                : doctor == null ? "N/A" : String.valueOf(doctor.getId());

        DoctorWelcomeBanner welcomeBanner = new DoctorWelcomeBanner(
                name,
                specialty,
                doctorId,
                adminAccount,
                "De Senta Ambroccio Hospital"
        );
        welcomeBanner.setBounds(20, 18, 815, 100);
        backgroundPanel.add(welcomeBanner);

        // ---------- search row ----------
        Src = new JLabel("Search:");
        Src.setBounds(30, 130, 70, 30);
        Src.setFont(new Font("Arial", Font.BOLD, 15));
        Src.setForeground(new Color(36, 91, 53));
        backgroundPanel.add(Src);

        SrcField = new JTextField();
        SrcField.setBounds(100, 130, 280, 30);
        SrcField.setFont(new Font("Arial", Font.PLAIN, 14));
        SrcField.setBackground(Color.WHITE);
        SrcField.setForeground(new Color(35, 65, 43));
        SrcField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(143, 185, 144), 1),
                BorderFactory.createEmptyBorder(4, 7, 4, 7)
        ));
        SrcField.setToolTipText(
                "Search by patient name, patient ID, date, urgency or concern"
        );
        backgroundPanel.add(SrcField);

        btnSearch = new JButton("Search");
        btnSearch.setBounds(390, 128, 100, 34);
        styleGreenButton(btnSearch, new Color(48, 125, 55));
        backgroundPanel.add(btnSearch);

        patientlist = new JLabel("Current appointments");
        patientlist.setBounds(30, 169, 500, 25);
        patientlist.setFont(new Font("Arial", Font.BOLD, 16));
        patientlist.setForeground(new Color(36, 91, 53));
        backgroundPanel.add(patientlist);

        // ---------- appointment table ----------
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
        tab.setRowHeight(25);
        tab.setFont(new Font("Arial", Font.PLAIN, 13));
        tab.setGridColor(new Color(193, 216, 194));
        tab.setSelectionBackground(new Color(191, 226, 190));
        tab.setSelectionForeground(Color.BLACK);
        tab.setFillsViewportHeight(true);
        tab.getTableHeader().setReorderingAllowed(false);
        tab.getTableHeader().setResizingAllowed(false);
        tab.getTableHeader().setBackground(new Color(39, 112, 54));
        tab.getTableHeader().setForeground(Color.WHITE);
        tab.getTableHeader().setFont(new Font("Arial", Font.BOLD, 13));
        tab.getTableHeader().setPreferredSize(new java.awt.Dimension(0, 29));

        // Alternating row colours; higher urgency levels are highlighted.
        tab.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object value, boolean selected,
                    boolean focused, int row, int col) {

                Component c = super.getTableCellRendererComponent(
                        t, value, selected, focused, row, col
                );

                if (!selected) {
                    c.setBackground(row % 2 == 0
                            ? Color.WHITE : new Color(243, 249, 240));
                }
                c.setForeground(Color.BLACK);

                if (col == 4 && value != null) {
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
        scroll.setBounds(30, 199, 795, 185);
        scroll.getViewport().setBackground(new Color(243, 249, 240));
        backgroundPanel.add(scroll);

        // ---------- bottom buttons ----------
        btnComplete = new JButton("Complete Visit");
        btnComplete.setBounds(30, 400, 150, 35);
        styleGreenButton(btnComplete, new Color(35, 111, 54));
        backgroundPanel.add(btnComplete);

        btnHistory = new JButton("Patient History");
        btnHistory.setBounds(190, 400, 150, 35);
        styleGreenButton(btnHistory, new Color(61, 143, 70));
        backgroundPanel.add(btnHistory);

        btnBack = new JButton("Back");
        btnBack.setBounds(725, 400, 100, 35);
        styleGreenButton(btnBack, new Color(35, 91, 53));
        backgroundPanel.add(btnBack);

        btnBack.addActionListener(this);
        btnSearch.addActionListener(this);
        btnComplete.addActionListener(this);
        btnHistory.addActionListener(this);
        getRootPane().setDefaultButton(btnSearch);

        // Populate the table after the interface components have been created.
        showAppointments("");

        setLocationRelativeTo(null);
        applyGreenButtonTheme();
        setVisible(true);
    }

    // Keeps dashboard buttons consistent with the hospital's green theme.
    private static void styleGreenButton(JButton button, Color background) {
        button.setBackground(background);
        button.setForeground(Color.WHITE);
        button.setFont(new Font("Arial", Font.BOLD, 13));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        button.setOpaque(true);
        button.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    }

    private static String safe(String value) {
        return value == null || value.trim().isEmpty() ? "Not specified" : value.trim();
    }

    private static String welcomeDisplayName(String name, boolean adminAccount) {
        String cleanName = safe(name);

        // Only doctor accounts receive the "Dr." title.
        if (adminAccount) {
            cleanName = cleanName.replaceFirst("(?i)^dr\\.?\\s*", "");
            return "Welcome, " + cleanName;
        }

        if (cleanName.toLowerCase().startsWith("dr.")) {
            return "Welcome, " + cleanName;
        }
        return "Welcome, Dr. " + cleanName;
    }

    private static String initials(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "DR";
        }

        String cleanName = name.trim();
        cleanName = cleanName.replaceFirst("(?i)^dr\\.?\\s*", "");
        String[] parts = cleanName.split("\\s+");

        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase();
        }
        return (parts[0].substring(0, 1)
                + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    /** Gradient welcome header with a circular initials avatar. */
    private static class DoctorWelcomeBanner extends JPanel {

        private final String doctorName;
        private final String specialty;
        private final String doctorId;
        private final boolean adminAccount;
        private final String hospitalName;

        DoctorWelcomeBanner(String doctorName, String specialty,
                String doctorId, boolean adminAccount, String hospitalName) {
            this.doctorName = doctorName;
            this.specialty = specialty;
            this.doctorId = doctorId;
            this.adminAccount = adminAccount;
            this.hospitalName = hospitalName;

            setLayout(null);
            setOpaque(false);

            Avatar avatar = new Avatar(doctorName);
            avatar.setBounds(28, 12, 76, 76);
            add(avatar);

            JLabel welcome = new JLabel(welcomeDisplayName(doctorName, adminAccount));
            welcome.setBounds(126, 13, 570, 34);
            welcome.setFont(new Font("Arial", Font.BOLD, 24));
            welcome.setForeground(Color.WHITE);
            add(welcome);

            String detailsText = specialty;
            if (doctorId != null && !doctorId.trim().isEmpty()) {
                detailsText += "  |  Doctor ID: " + doctorId;
            }
            JLabel details = new JLabel(detailsText);
            details.setBounds(128, 48, 620, 21);
            details.setFont(new Font("Arial", Font.PLAIN, 14));
            details.setForeground(new Color(241, 250, 247));
            add(details);

            JLabel hospital = new JLabel("\u25A6  " + hospitalName);
            hospital.setBounds(128, 70, 620, 20);
            hospital.setFont(new Font("Arial", Font.PLAIN, 13));
            hospital.setForeground(new Color(241, 250, 247));
            add(hospital);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            GradientPaint gradient = new GradientPaint(
                    0, 0, new Color(31, 91, 57),
                    getWidth(), getHeight(), new Color(39, 111, 62)
            );
            g2.setPaint(gradient);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 25, 25);
            g2.dispose();
        }
    }

    /** Circular avatar displaying the doctor's initials. */
    private static class Avatar extends JPanel {

        private final String text;

        Avatar(String doctorName) {
            this.text = initials(doctorName);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            int size = Math.min(getWidth(), getHeight()) - 4;
            int x = (getWidth() - size) / 2;
            int y = (getHeight() - size) / 2;
            Ellipse2D circle = new Ellipse2D.Double(x, y, size, size);

            g2.setColor(Color.WHITE);
            g2.fill(circle);
            g2.setColor(new Color(226, 243, 236));
            g2.fill(new Ellipse2D.Double(x + 4, y + 4, size - 8, size - 8));

            g2.setColor(new Color(39, 112, 54));
            g2.setFont(new Font("Arial", Font.BOLD, 24));
            java.awt.FontMetrics fm = g2.getFontMetrics();
            int textX = (getWidth() - fm.stringWidth(text)) / 2;
            int textY = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(text, textX, textY);

            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(3f));
            g2.draw(circle);
            g2.dispose();
        }
    }

    private static String nz(String s) {
        return (s == null) ? "" : s;
    }

    // Loads appointments from MySQL and displays appointments for this doctor.
    private int showAppointments(String keyword) {
        AppointmentManager manager = AppointmentManager.getInstance();
        manager.loadFromDatabase();

        patientsched.setRowCount(0);

        List<Appointments> appointments;
        if (doctor != null) {
            appointments = manager.getAppointmentsForDoctor(doctor.getName());
        } else {
            // Retained for existing callers that open this screen without a doctor.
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

        if (key.isEmpty()) {
            patientlist.setText("Current appointments (" + shown + ")");
        } else {
            patientlist.setText("Search results for \"" + keyword.trim()
                    + "\" (" + shown + ")");
        }
        return shown;
    }

    // Completes the selected appointment and saves the treatment notes.
    private void completeSelected() {
        int row = tab.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this,
                    "Select an appointment in the table first.");
            return;
        }

        int appointmentId = Integer.parseInt(
                String.valueOf(patientsched.getValueAt(row, 0))
        );
        String patientName = String.valueOf(patientsched.getValueAt(row, 1));

        JTextArea notes = new JTextArea(5, 30);
        notes.setLineWrap(true);
        notes.setWrapStyleWord(true);
        Object[] form = {
            "Treatment / diagnosis notes for " + patientName + ":",
            new JScrollPane(notes)
        };

        int choice = JOptionPane.showConfirmDialog(
                this, form, "Complete Visit",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE
        );
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        String text = notes.getText().trim();
        if (text.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Please enter the treatment notes.");
            return;
        }

        if (AppointmentManager.getInstance().completeAppointment(appointmentId, text)) {
            showAppointments(SrcField.getText());
            JOptionPane.showMessageDialog(this,
                    "Visit completed and saved to the patient's history.");
        } else {
            JOptionPane.showMessageDialog(this,
                    "Could not save the treatment to the database.");
        }
    }

    // Displays the patient's visit and treatment report for the selected appointment.
    private void showHistory() {
        int row = tab.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this,
                    "Select an appointment in the table first.");
            return;
        }

        int patientId;
        try {
            patientId = Integer.parseInt(
                    String.valueOf(patientsched.getValueAt(row, 6))
            );
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "This appointment has no valid Patient ID.");
            return;
        }

        JTextArea area = new JTextArea(
                new ReportManager().patientReport(patientId), 22, 55
        );
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 13));
        JOptionPane.showMessageDialog(
                this, new JScrollPane(area),
                "Patient History", JOptionPane.PLAIN_MESSAGE
        );
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == btnBack) {
            HospitalSysApp menu = new HospitalSysApp();
            this.setVisible(false);
            menu.setVisible(true);
        } else if (e.getSource() == btnComplete) {
            completeSelected();
        } else if (e.getSource() == btnHistory) {
            showHistory();
        } else if (e.getSource() == btnSearch) {
            String keyword = SrcField.getText().trim();
            int shown = showAppointments(keyword);
            if (shown == 0 && !keyword.isEmpty()) {
                JOptionPane.showMessageDialog(
                        this,
                        "No matching appointments found.",
                        "Search Result",
                        JOptionPane.INFORMATION_MESSAGE
                );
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
