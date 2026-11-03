package agosalert.ui;

import agosalert.service.AuthService;
import javax.swing.*;
import java.awt.*;

public class LoginDialog extends JDialog {
    private JTextField usernameField;
    private JPasswordField passwordField;
    private boolean succeeded = false;
    private final AuthService authService;

    public LoginDialog(Frame parent, AuthService authService) {
        super(parent, "AgosAlert - Login / Register", true);
        this.authService = authService;

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints cs = new GridBagConstraints();
        cs.fill = GridBagConstraints.HORIZONTAL;

        JLabel lbUsername = new JLabel("Username: ");
        cs.gridx = 0; cs.gridy = 0; cs.gridwidth = 1;
        panel.add(lbUsername, cs);

        usernameField = new JTextField(20);
        cs.gridx = 1; cs.gridy = 0;
        panel.add(usernameField, cs);

        JLabel lbPassword = new JLabel("Password: ");
        cs.gridx = 0; cs.gridy = 1;
        panel.add(lbPassword, cs);

        passwordField = new JPasswordField(20);
        cs.gridx = 1; cs.gridy = 1;
        panel.add(passwordField, cs);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 10, 20));

        JButton btnLogin = new JButton("Login");
        btnLogin.addActionListener(e -> {
            if (authService.login(getUsername(), getPassword())) {
                JOptionPane.showMessageDialog(LoginDialog.this,
                        "Hi " + getUsername() + "! Login successful.",
                        "Success", JOptionPane.INFORMATION_MESSAGE);
                succeeded = true;
                dispose();
            } else {
                JOptionPane.showMessageDialog(LoginDialog.this,
                        "Invalid username or password.",
                        "Login Failed", JOptionPane.ERROR_MESSAGE);
                passwordField.setText("");
            }
        });

        JButton btnRegister = new JButton("Create Account");
        btnRegister.addActionListener(e -> {
            if (authService.register(getUsername(), getPassword())) {
                JOptionPane.showMessageDialog(LoginDialog.this,
                        "Account created successfully! You can now log in.",
                        "Registration Success", JOptionPane.INFORMATION_MESSAGE);
                passwordField.setText("");
            } else {
                JOptionPane.showMessageDialog(LoginDialog.this,
                        "Registration failed (Username may already exist or fields are empty).",
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel bp = new JPanel();
        bp.add(btnLogin);
        bp.add(btnRegister);

        getContentPane().add(panel, BorderLayout.CENTER);
        getContentPane().add(bp, BorderLayout.PAGE_END);

        pack();
        setResizable(false);
        setLocationRelativeTo(parent);
    }

    public String getUsername() {
        return usernameField.getText().trim();
    }

    public String getPassword() {
        return new String(passwordField.getPassword());
    }

    public boolean isSucceeded() {
        return succeeded;
    }
}