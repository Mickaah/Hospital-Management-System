package hospitalmanagementsystem.GUI;

import hospitalmanagementsystem.logic.DoctorManager;
import hospitalmanagementsystem.model.Doctor;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

// Add, update, delete and search doctors. This screen requires an authenticated ADMIN account.
public class DoctorAdminTab extends JFrame implements ActionListener {
    private static final Font FONT = new Font("Arial", Font.BOLD, 14);

    private final JTextField nameF = new JTextField(), specF = new JTextField(),
            userF = new JTextField(), searchF = new JTextField();
    private final JPasswordField passF = new JPasswordField();
    private final JButton btnAdd = new JButton("Add"), btnUpdate = new JButton("Update"),
            btnDelete = new JButton("Delete"), btnBack = new JButton("Back"),
            btnSearch = new JButton("Search"), btnAll = new JButton("Show All");
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Name", "Specialty", "Patients"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tab = new JTable(model);
    private final JPanel panel = new JPanel(null) { 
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
    private final DoctorManager mgr = DoctorManager.getInstance();
    private final List<Doctor> shown = new ArrayList<>();   // same order as the table rows

    public DoctorAdminTab(Doctor authenticatedAccount) {
        // Defense in depth: the login screen checks the role before opening this page,
        // and this constructor independently rejects non-admin accounts.
        if (authenticatedAccount == null
                || !"ADMIN".equalsIgnoreCase(authenticatedAccount.getRole())) {
            JOptionPane.showMessageDialog(
                    null,
                    "Access denied. Only an administrator can manage doctor accounts.",
                    "Administrator Access Required",
                    JOptionPane.ERROR_MESSAGE
            );
            dispose();
            return;
        }

        setTitle("HOSPITAL MANAGEMENT APP - Doctors");
        setSize(870, 520);
        panel.setBackground(new Color(153, 197, 144));
        setContentPane(panel);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JLabel title = new JLabel("Manage Doctors");
        title.setFont(new Font("Arial", Font.PLAIN, 20));
        place(title, 10, 5, 280, 40);

        label("Name:", 10, 45);          put(nameF, 140, 55, 230, 22);
        label("Specialty:", 10, 80);     put(specF, 140, 90, 230, 22);
        label("Username:", 400, 45);     put(userF, 540, 55, 270, 22);
        label("Password:", 400, 80);     put(passF, 540, 90, 270, 22);
        userF.setToolTipText("Username and password are only needed when adding a doctor.");

        label("Search:", 10, 115);       put(searchF, 140, 125, 230, 22);
        place(btnSearch, 380, 124, 100, 24);
        place(btnAll, 490, 124, 110, 24);

        tab.getTableHeader().setReorderingAllowed(false);
        tab.getTableHeader().setBackground(Color.decode("#bdfdc5"));
        tab.getSelectionModel().addListSelectionListener(e -> {
            int row = tab.getSelectedRow();
            if (!e.getValueIsAdjusting() && row >= 0 && row < shown.size()) {
                nameF.setText(shown.get(row).getName());
                specF.setText(shown.get(row).getSpecialty());
            }
        });
        place(new JScrollPane(tab), 10, 165, 810, 220);

        place(btnAdd, 390, 410, 100, 40);
        place(btnUpdate, 500, 410, 100, 40);
        place(btnDelete, 610, 410, 100, 40);
        place(btnBack, 720, 410, 100, 40);
        for (JButton b : new JButton[]{btnAdd, btnUpdate, btnDelete, btnBack, btnSearch, btnAll}) {
            b.addActionListener(this);
        }

        showDoctors(mgr.getAllDoctors());
        applyGreenButtonTheme();
        setVisible(true);
    }

    private void place(JComponent c, int x, int y, int w, int h) {
        c.setBounds(x, y, w, h);
        panel.add(c);
    }

    private void put(JComponent c, int x, int y, int w, int h) {
        c.setFont(FONT);
        place(c, x, y, w, h);
    }

    private void label(String text, int x, int y) {
        put(new JLabel(text), x, y, 125, 50);
    }

    private void msg(String text) {
        JOptionPane.showMessageDialog(this, text);
    }

    private void showDoctors(List<Doctor> doctors) {
        model.setRowCount(0);
        shown.clear();
        for (Doctor d : doctors) {
            shown.add(d);
            model.addRow(new Object[]{d.getId(), d.getName(), d.getSpecialty(),
                d.getAssignedPatientIds().size()});
        }
    }

    private void clearFields() {
        nameF.setText("");
        specF.setText("");
        userF.setText("");
        passF.setText("");
    }

    private Doctor selectedDoctor() {
        int row = tab.getSelectedRow();
        if (row == -1) {
            msg("Select a doctor in the table first.");
            return null;
        }
        return shown.get(row);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        Object s = e.getSource();
        if (s == btnBack) {
            new HospitalSysApp().setVisible(true);
            dispose();
        } else if (s == btnAll) {
            searchF.setText("");
            showDoctors(mgr.getAllDoctors());
        } else if (s == btnSearch) {
            showDoctors(mgr.searchDoctorsByName(searchF.getText()));
        } else if (s == btnAdd) {
            Doctor d = mgr.registerDoctor(nameF.getText(), specF.getText(),
                    userF.getText(), new String(passF.getPassword()));
            if (d == null) {
                msg("Could not add the doctor.\nFill in every field, use a unique username, and enter a password with at least 8 characters.");
                return;
            }
            clearFields();
            showDoctors(mgr.getAllDoctors());
            msg("Doctor added with ID " + d.getId() + ".");
        } else if (s == btnUpdate) {
            Doctor d = selectedDoctor();
            if (d == null) {
                return;
            }
            if (!mgr.updateDoctor(d.getId(), nameF.getText(), specF.getText())) {
                msg("Could not update the doctor. Name and specialty cannot be empty.");
                return;
            }
            clearFields();
            showDoctors(mgr.getAllDoctors());
            msg("Doctor updated.");
        } else if (s == btnDelete) {
            Doctor d = selectedDoctor();
            if (d == null) {
                return;
            }
            if (JOptionPane.showConfirmDialog(this, "Delete " + d + "?", "Confirm",
                    JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
                return;
            }
            if (!mgr.removeDoctor(d.getId())) {
                msg("Could not delete the doctor.\nA doctor with appointment history cannot be removed.");
                return;
            }
            clearFields();
            showDoctors(mgr.getAllDoctors());
        }
    }

    // Lets you test this screen with Run File (Shift+F6); it starts at the
    // administrator login screen, so a doctor account cannot open this page.
    public static void main(String[] args) {
        hospitalmanagementsystem.database.DataBaseConnection.initialize();
        SwingUtilities.invokeLater(() -> new Doctortab(true));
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