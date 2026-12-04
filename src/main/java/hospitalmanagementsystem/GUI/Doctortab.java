/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package hospitalmanagementsystem.GUI;

import hospitalmanagementsystem.util.ResourceLoader;

import java.awt.Color;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.JFrame;
import java.util.LinkedList;
import javax.swing.*;
// Gives access to the registered doctors, used to check the login
import hospitalmanagementsystem.logic.DoctorManager;
// Doctor model, used for the doctor who logs in
import hospitalmanagementsystem.model.Doctor;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;

/**
 *
 * @author Mikeyks
 */
public class Doctortab extends JFrame implements ActionListener{
    private JLabel txtTop, logName, logPass;
    // Password box hides the typed characters
    private JTextField txtName;
    private JPasswordField txtPass;
    private JButton btnLogin, btnBack;
    private JPanel backgroundPanel;
    private ImageIcon image;
    // What the log-in opens after a successful log-in
    public static final int MODE_DOCTOR = 0;    // the doctor home page
    public static final int MODE_ADMIN = 1;     // DoctorAdminTab (manage doctors)
    public static final int MODE_BOOKING = 2;   // Patienttab (front desk: register patient and book appointment)
    private final int mode;
    //comment
    
    // Normal doctor log-in (same as before)
    public Doctortab(){
        this(MODE_DOCTOR);
    }
    
    // Kept for existing callers: true = log-in for managing doctors
    public Doctortab(boolean adminMode){
        this(adminMode ? MODE_ADMIN : MODE_DOCTOR);
    }
    
    // Same log-in screen for every purpose; the mode decides what opens after a valid log-in
    public Doctortab(int mode){
        this.mode = mode;
        
        setTitle("HOSPITAL MANAGEMENT APP");
        setSize(900, 500);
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
        this.setLocationRelativeTo(null);
        
        String loginTitle = mode == MODE_BOOKING ? "Staff Log-In"
                : mode == MODE_ADMIN ? "Administrator Log-In" : "Doctor Log-In";
        txtTop = new JLabel(loginTitle);
txtTop.setBounds(150, 100, 600, 55);
txtTop.setHorizontalAlignment(SwingConstants.CENTER);
txtTop.setFont(new Font("Western", Font.PLAIN, 36));
add(txtTop);
        
        logName = new JLabel("Username:");
        logName.setBounds(200, 200, 100, 20);
        logName.setFont(new Font("Western", Font.PLAIN, 20));
        add(logName);
        
        txtName = new JTextField();
        txtName.setBounds(320, 195, 280, 30);
        txtName.setFont(new Font("Western", Font.PLAIN, 20));
        add(txtName);
        
        logPass = new JLabel("Password:");
        logPass.setBounds(200, 260, 100, 20);
        logPass.setFont(new Font("Western", Font.PLAIN, 20));
        add(logPass);
        
        txtPass = new JPasswordField();
        txtPass.setBounds(320, 255, 280, 30);
        txtPass.setFont(new Font("Western", Font.PLAIN, 20));
        add(txtPass);
        
        btnBack = new JButton("Back");
        btnBack.setBounds(320, 350, 100, 40);
        add(btnBack);
        
        btnLogin = new JButton("Log-In");
        btnLogin.setBounds(500, 350, 100, 40);
        add(btnLogin);
        
        btnBack.addActionListener(this);
        btnLogin.addActionListener(this);
        applyGreenButtonTheme();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if(e.getSource() == btnBack){
            hospitalmanagementsystem.GUI.HospitalSysApp menu = new hospitalmanagementsystem.GUI.HospitalSysApp();
            this.setVisible(false);
            menu.setVisible(true);
        }
        else if (e.getSource()== btnLogin) {
            
            // Checks the typed username and password against the doctors registered in DoctorManager
            String username = txtName.getText().trim();
            String password = new String(txtPass.getPassword());
            
            // Stops here and shows a message if either box is empty
            if (username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter your username and password.");
                return;
            }
            
            // Asks DoctorManager for the doctor with this login; null means no doctor matches
            Doctor loggedIn = DoctorManager.getInstance().login(username, password);
            if (loggedIn == null) {
                JOptionPane.showMessageDialog(this, "Invalid username or password.",
                        "Log-In Failed", JOptionPane.ERROR_MESSAGE);
                txtPass.setText("");
                return;
            }
            
            // Only accounts with the explicit ADMIN role may open doctor management.
            if (mode == MODE_ADMIN) {
                if (!"ADMIN".equalsIgnoreCase(loggedIn.getRole())) {
                    JOptionPane.showMessageDialog(this,
                            "Access denied. Only an administrator account can manage doctors.",
                            "Administrator Access Required",
                            JOptionPane.ERROR_MESSAGE);
                    txtPass.setText("");
                    return;
                }
                // Pass the authenticated account to the protected admin screen.
                // DoctorAdminTab performs its own role check as a second safeguard.
                new hospitalmanagementsystem.GUI.DoctorAdminTab(loggedIn);
                this.setVisible(false);
                return;
            }
            
            // Front Desk access is limited to ADMIN and STAFF accounts.
            // A DOCTOR account must use the Doctor Dashboard instead.
            if (mode == MODE_BOOKING) {
                String role = loggedIn.getRole();
                boolean canUseFrontDesk = "ADMIN".equalsIgnoreCase(role)
                        || "STAFF".equalsIgnoreCase(role);

                if (!canUseFrontDesk) {
                    JOptionPane.showMessageDialog(this,
                            "Access denied. Only Admin or Staff accounts can register patients and book appointments.",
                            "Front Desk Access Required",
                            JOptionPane.ERROR_MESSAGE);
                    txtPass.setText("");
                    return;
                }

                new hospitalmanagementsystem.GUI.Patienttab(loggedIn);
                this.setVisible(false);
                return;
            }
            
            //Caller part to DoctorHomepage
            // Passes the logged-in doctor so the home page can show their name, specialty and ID
            hospitalmanagementsystem.GUI.Doctorhomepage app =new hospitalmanagementsystem.GUI.Doctorhomepage(loggedIn);
            this.setVisible(false);
           app.setVisible(true);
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