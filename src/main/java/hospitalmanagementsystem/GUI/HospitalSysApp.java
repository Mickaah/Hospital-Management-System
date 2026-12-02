/*
 * Description: A system for managing patient records, doctor appointments, and treatment history in hospitals.
Key Features:
Add, update, delete, and search for patients and doctors.
Schedule and manage appointments.
Generate reports on patient visits and treatments.
Class Structure:
Patient: Properties include id, name, age, medicalHistory, and appointments.
Doctor: Properties include id, name, specialty, and patients.
Appointment: Properties include appointmentId, patientId, doctorId, and date.
Data Structures/Algorithms:
Use a binary search tree for organizing patients by ID.
Implement priority queues for managing appointment scheduling based on urgency.
Use hashing for quick patient verification.

reference list:
DoA = Date of Appointment
 */

package hospitalmanagementsystem.GUI;

import hospitalmanagementsystem.util.ResourceLoader;

import hospitalmanagementsystem.database.AppointmentDAO;
import hospitalmanagementsystem.dsa.SystemDataStructures;
import hospitalmanagementsystem.logic.DoctorManager;
import hospitalmanagementsystem.model.Appointments;
import hospitalmanagementsystem.model.Patient;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.*;
import javax.swing.border.Border;

/**
 *
 * @author Mikeyks
 */
public class HospitalSysApp extends JFrame implements ActionListener {

    private static final Color DARK_GREEN = new Color(36, 94, 60);
    private static final Color CARD_BORDER = new Color(190, 215, 186);

    private JButton gtpatient, gtdoc, gtappt, gtdocadmin, gtcheck, appinfo;
    private JTextField patientIdField;
    private JLabel clockLabel, patientsCount, waitingCount, doctorsCount;
    private JPanel backgroundPanel;
    private javax.swing.Timer clock;

    public HospitalSysApp() {
        setTitle("De Senta Ambroccio Hospital App");
        setSize(900, 620);
        setResizable(false);
        setLayout(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        backgroundPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                // Top-to-bottom gradient
                g2d.setPaint(new GradientPaint(0f, 0f, new Color(153, 197, 144),
                        0f, getHeight(), new Color(218, 238, 214)));
                g2d.fillRect(0, 0, getWidth(), getHeight());
                g2d.dispose();
            }
        };
        backgroundPanel.setLayout(null);
        backgroundPanel.setBackground(new Color(153, 197, 144));
        setContentPane(backgroundPanel);

        // logo (also used as the taskbar icon)
        ImageIcon image = ResourceLoader.getLogoIcon();
        Image logo = image.getImage();
        setIconImage(logo.getScaledInstance(120, 120, Image.SCALE_SMOOTH));

        // ---------- header bar ----------
        JPanel header = new JPanel(null);
        header.setBackground(DARK_GREEN);
        header.setBounds(0, 0, 900, 100);
        backgroundPanel.add(header);

        JLabel hoslogo = new JLabel(new ImageIcon(logo.getScaledInstance(76, 76, Image.SCALE_SMOOTH)));
        hoslogo.setBounds(25, 12, 76, 76);
        header.add(hoslogo);

        JLabel title = new JLabel("De Santa Ambroccio Hospital");
        title.setBounds(115, 16, 520, 40);
        title.setFont(new Font("Arial", Font.BOLD, 28));
        title.setForeground(Color.WHITE);
        header.add(title);

        JLabel subtitle = new JLabel("Hospital Management System");
        subtitle.setBounds(117, 56, 400, 24);
        subtitle.setFont(new Font("Arial", Font.PLAIN, 16));
        subtitle.setForeground(new Color(200, 230, 200));
        header.add(subtitle);

        clockLabel = new JLabel();
        clockLabel.setBounds(560, 22, 315, 56);
        clockLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        clockLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        clockLabel.setForeground(Color.WHITE);
        header.add(clockLabel);

        // ---------- live numbers ----------
        patientsCount = statCard("Registered patients", 30, new Color(46, 125, 50));
        waitingCount = statCard("Waiting appointments", 315, new Color(239, 108, 0));
        doctorsCount = statCard("Doctors on staff", 600, new Color(21, 101, 192));

        // ---------- patient area (no log-in): read-only check of their own appointments ----------
        JPanel patientCard = areaCard(30, 230, 400, 320, "PATIENT SERVICES", "No log-in needed",
                new Color(46, 125, 50));

        JLabel ask = new JLabel("Enter your Patient ID to see your appointments.");
        ask.setBounds(20, 82, 360, 22);
        ask.setFont(new Font("Arial", Font.PLAIN, 14));
        patientCard.add(ask);

        patientIdField = new JTextField();
        patientIdField.setBounds(20, 114, 250, 40);
        patientIdField.setFont(new Font("Arial", Font.PLAIN, 18));
        patientIdField.addActionListener(this);          // Enter key checks
        patientCard.add(patientIdField);

        gtcheck = flatButton("Check", new Color(46, 125, 50));
        gtcheck.setBounds(280, 114, 100, 40);
        patientCard.add(gtcheck);

        JLabel note = new JLabel("<html><b>New patient, or need to book?</b><br>"
                + "Please go to the front desk. Staff will register you, verify your Patient ID "
                + "and book your appointment.</html>");
        note.setBounds(22, 185, 360, 100);
        note.setFont(new Font("Arial", Font.PLAIN, 13));
        note.setForeground(new Color(80, 80, 80));
        patientCard.add(note);
        
        appinfo = flatButton("About Us", new Color(21, 101, 192));
        appinfo.setBounds(22, 280, 150, 30);
        patientCard.add(appinfo);

        // ---------- staff area (log-in required) ----------
        JPanel staffCard = areaCard(460, 230, 410, 320, "STAFF AREA", "Log-in required",
                new Color(21, 101, 192));

        gtpatient = flatButton("Register / Book Appointment", new Color(0, 121, 107));
        gtpatient.setBounds(20, 80, 370, 50);
        staffCard.add(gtpatient);

        gtdoc = flatButton("Staff Log in (Doctor)", new Color(21, 101, 192));
        gtdoc.setBounds(20, 140, 370, 50);
        staffCard.add(gtdoc);

        gtappt = flatButton("See Appointment Dates", new Color(239, 108, 0));
        gtappt.setBounds(20, 200, 370, 50);
        staffCard.add(gtappt);

        gtdocadmin = flatButton("Manage Doctors (Admin)", new Color(106, 27, 154));
        gtdocadmin.setBounds(20, 260, 370, 50);
        staffCard.add(gtdocadmin);

        loadStats();

        // live clock; stops while this window is hidden so old menus do not keep running
        updateClock();
        clock = new javax.swing.Timer(1000, e -> updateClock());
        clock.start();
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentHidden(ComponentEvent e) {
                clock.stop();
            }

            @Override
            public void componentShown(ComponentEvent e) {
                updateClock();
                clock.start();
            }
        });

        setLocationRelativeTo(null);
        setVisible(true);
    }

    // A white panel with a coloured title strip and a short note under it
    private JPanel areaCard(int x, int y, int w, int h, String title, String note, Color accent) {
        JPanel card = new JPanel(null);
        card.setBackground(Color.WHITE);
        card.setBounds(x, y, w, h);
        card.setBorder(BorderFactory.createLineBorder(CARD_BORDER));

        JLabel head = new JLabel("   " + title);
        head.setOpaque(true);
        head.setBackground(accent);
        head.setForeground(Color.WHITE);
        head.setFont(new Font("Arial", Font.BOLD, 15));
        head.setBounds(0, 0, w, 38);
        card.add(head);

        JLabel sub = new JLabel(note);
        sub.setBounds(20, 46, w - 40, 24);
        sub.setFont(new Font("Arial", Font.ITALIC, 13));
        sub.setForeground(new Color(90, 90, 90));
        card.add(sub);

        backgroundPanel.add(card);
        return card;
    }

    // A flat coloured button that gets darker when the mouse is over it
    private JButton flatButton(String text, Color color) {
        JButton b = new JButton(text);
        b.setFont(new Font("Arial", Font.BOLD, 16));
        b.setBackground(color);
        b.setForeground(Color.WHITE);
        b.setOpaque(true);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                b.setBackground(color.darker());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                b.setBackground(color);
            }
        });
        b.addActionListener(this);
        return b;
    }

    // A white card with a big number and a caption; returns the number label so it can be filled in later
    private JLabel statCard(String caption, int x, Color accent) {
        JPanel card = new JPanel(null);
        card.setBackground(Color.WHITE);
        card.setBounds(x, 120, 270, 90);
        card.setBorder(cardBorder(accent));

        JLabel number = new JLabel("-", SwingConstants.CENTER);
        number.setBounds(0, 10, 270, 45);
        number.setFont(new Font("Arial", Font.BOLD, 32));
        number.setForeground(accent);
        card.add(number);

        JLabel cap = new JLabel(caption, SwingConstants.CENTER);
        cap.setBounds(0, 58, 270, 22);
        cap.setFont(new Font("Arial", Font.PLAIN, 14));
        cap.setForeground(new Color(90, 90, 90));
        card.add(cap);

        backgroundPanel.add(card);
        return number;
    }

    private Border cardBorder(Color accent) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CARD_BORDER),
                BorderFactory.createMatteBorder(0, 6, 0, 0, accent));
    }

    // Fills the three numbers from the database; shows "-" if something is not available
    private void loadStats() {
        try {
            patientsCount.setText(String.valueOf(SystemDataStructures.getInstance().getAllPatientsSorted().size()));
        } catch (Exception ex) {
            patientsCount.setText("-");
        }
        try {
            waitingCount.setText(String.valueOf(new AppointmentDAO().getAll().size()));
        } catch (Exception ex) {
            waitingCount.setText("-");
        }
        try {
            doctorsCount.setText(String.valueOf(DoctorManager.getInstance().getAllDoctors().size()));
        } catch (Exception ex) {
            doctorsCount.setText("-");
        }
    }

    private void updateClock() {
        LocalDateTime now = LocalDateTime.now();
        clockLabel.setText("<html><div style='text-align:right'>"
                + now.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy"))
                + "<br><b style='font-size:18px'>"
                + now.format(DateTimeFormatter.ofPattern("hh:mm:ss a"))
                + "</b></div></html>");
    }

    // Read-only check for patients: verifies the ID (hash table) and lists their upcoming appointments.
    // Only the date and doctor are shown, never the medical history or concern.
    private void checkMyAppointments() {
        String text = patientIdField.getText().trim();
        int id;
        try {
            id = Integer.parseInt(text);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter your Patient ID (numbers only).");
            return;
        }

        SystemDataStructures sds = SystemDataStructures.getInstance();
        if (!sds.verifyPatientExists(id)) {
            JOptionPane.showMessageDialog(this,
                    "No patient is registered with that ID.\nPlease go to the front desk.");
            return;
        }

        Patient p = sds.findPatient(id);
        StringBuilder lines = new StringBuilder();
        int upcoming = 0;
        for (Appointments a : new AppointmentDAO().getByPatientId(id)) {
            if (Appointments.STATUS_DONE.equals(a.getStatus())) {
                continue;                                   // finished visits are not upcoming
            }
            upcoming++;
            lines.append("- ").append(a.getAppointmentDate())
                    .append("  with ").append(a.getDoctorName()).append('\n');
        }

        String message = "Hello, " + p.getName() + ".\n\n"
                + (upcoming == 0 ? "You have no upcoming appointments."
                        : "Your upcoming appointments:\n" + lines);
        JOptionPane.showMessageDialog(this, message, "My Appointments", JOptionPane.INFORMATION_MESSAGE);
        patientIdField.setText("");
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == gtcheck || e.getSource() == patientIdField) {
            checkMyAppointments();
        }
        else if (e.getSource() == gtpatient) {
            // booking is done by staff, so it asks for the staff log-in first
            new hospitalmanagementsystem.GUI.Doctortab(hospitalmanagementsystem.GUI.Doctortab.MODE_BOOKING);
            this.setVisible(false);
        }
        else if (e.getSource() == gtdoc) {
            hospitalmanagementsystem.GUI.Doctortab doc = new hospitalmanagementsystem.GUI.Doctortab();
            this.setVisible(false);
            doc.setVisible(true);
        }
        else if (e.getSource() == gtappt) {
            hospitalmanagementsystem.GUI.Appointmenthomepage appt = new hospitalmanagementsystem.GUI.Appointmenthomepage();
            this.setVisible(false);
            appt.setVisible(true);
        }
        else if (e.getSource() == gtdocadmin) {
            new hospitalmanagementsystem.GUI.Doctortab(hospitalmanagementsystem.GUI.Doctortab.MODE_ADMIN);   // doctor log-in first; it then opens DoctorAdminTab
            this.setVisible(false);
        }
        else if (e.getSource() == appinfo){
            hospitalmanagementsystem.GUI.AboutUs about = new hospitalmanagementsystem.GUI.AboutUs();
            this.setVisible(false);
            about.setVisible(true);
        }
    }
}