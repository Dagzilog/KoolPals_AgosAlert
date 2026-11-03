package agosalert.ui;

import agosalert.model.User;
import agosalert.service.AuthService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;


public class LoginDialog extends JDialog {
    private JTextField userField;
    private JPasswordField passField;
    private JComboBox<String> roleComboBox;
    private User loggedInUser;
    private final AuthService authService;
    private boolean openRegisterRequested;

    public LoginDialog(Frame parent, AuthService authService) {
        super(parent, "AgosAlert — Login", true);
        this.authService = authService;

        // Match dashboard background theme (#f0f4f8)
        JPanel mainPanel = new JPanel(new GridBagLayout());
        mainPanel.setBackground(new Color(240, 244, 248));
        mainPanel.setBorder(new EmptyBorder(25, 25, 25, 25));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(10, 10, 10, 10);

        // Header Title matching dashboard typography
        JLabel titleLabel = new JLabel("Welcome to AgosAlert");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
        titleLabel.setForeground(new Color(33, 37, 41));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        mainPanel.add(titleLabel, gbc);

        // Username Field
        JLabel lbUsername = new JLabel("Username");
        lbUsername.setFont(new Font("Arial", Font.BOLD, 12));
        lbUsername.setForeground(new Color(100, 110, 120));
        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 2;
        mainPanel.add(lbUsername, gbc);

        userField = new JTextField(20);
        userField.setFont(new Font("Arial", Font.PLAIN, 14));
        userField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 210, 220)),
            BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        mainPanel.add(userField, gbc);

        // Password Field
        JLabel lbPassword = new JLabel("Password");
        lbPassword.setFont(new Font("Arial", Font.BOLD, 12));
        lbPassword.setForeground(new Color(100, 110, 120));
        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2;
        mainPanel.add(lbPassword, gbc);

        passField = new JPasswordField(20);
        passField.setFont(new Font("Arial", Font.PLAIN, 14));
        passField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 210, 220)),
            BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));
        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2;
        mainPanel.add(passField, gbc);

        // Role Selector
        JLabel lbRole = new JLabel("Select Role");
        lbRole.setFont(new Font("Arial", Font.BOLD, 12));
        lbRole.setForeground(new Color(100, 110, 120));
        gbc.gridx = 0; gbc.gridy = 5; gbc.gridwidth = 2;
        mainPanel.add(lbRole, gbc);

        roleComboBox = new JComboBox<>(new String[]{"VIEWER", "ADMIN"});
        roleComboBox.setFont(new Font("Arial", Font.PLAIN, 14));
        gbc.gridx = 0; gbc.gridy = 6; gbc.gridwidth = 2;
        mainPanel.add(roleComboBox, gbc);

        // Buttons Panel (Matching dashboard action button style #007acc)
        JButton btnLogin = new JButton("Login");
        styleButton(btnLogin, new Color(0, 122, 204));
        btnLogin.addActionListener(e -> {
            String selectedRole = (String) roleComboBox.getSelectedItem();
            User user = authService.login(getUsername(), getPassword(), selectedRole);
            if (user != null) {
                loggedInUser = user;
                dispose();
            } else {
                JOptionPane.showMessageDialog(LoginDialog.this,
                        "Invalid credentials or incorrect role selection.",
                        "Login Failed", JOptionPane.ERROR_MESSAGE);
            }
        });

        JButton btnCreateAcc = new JButton("Create Account");
        styleButton(btnCreateAcc, new Color(108, 117, 125));
        btnCreateAcc.addActionListener(e -> {
            openRegisterRequested = true;
            dispose();
        });

        JPanel buttonPanel = new JPanel(new GridLayout(1, 2, 10, 0));
        buttonPanel.setBackground(new Color(240, 244, 248));
        buttonPanel.add(btnLogin);
        buttonPanel.add(btnCreateAcc);

        gbc.gridx = 0; gbc.gridy = 7; gbc.gridwidth = 2;
        gbc.insets = new Insets(15, 10, 5, 10);
        mainPanel.add(buttonPanel, gbc);

        getContentPane().add(mainPanel);
        pack();
        setResizable(false);
        setLocationRelativeTo(parent);
    }

    private void styleButton(JButton btn, Color bg) {
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Arial", Font.BOLD, 13));
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
    }

    public String getUsername() { return userField.getText().trim(); }
    public String getPassword() { return new String(passField.getPassword()); }
    public User getLoggedInUser() { return loggedInUser; }
    public boolean isOpenRegisterRequested() { return openRegisterRequested; }
}