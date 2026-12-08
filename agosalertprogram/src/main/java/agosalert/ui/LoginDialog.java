package agosalert.ui;

import agosalert.model.User;
import agosalert.service.AuthService;

import javax.swing.*;
import java.awt.*;

/** "Welcome back" sign-in screen (glass look on the night-sky gradient). */
public class LoginDialog extends AuthKit.GlassDialog {
    private final JTextField userField = new JTextField();
    private final JPasswordField passField = new JPasswordField();
    private final AuthKit.RoleToggle roleToggle = new AuthKit.RoleToggle();
    private final JLabel status = AuthKit.statusLabel();
    private final AuthService authService;

    private User loggedInUser;
    private boolean openRegisterRequested;

    public LoginDialog(Frame parent, AuthService authService) {
        this(parent, authService, null);
    }

    /** @param prefillUsername shown in the username box (e.g. right after creating an account). */
    public LoginDialog(Frame parent, AuthService authService, String prefillUsername) {
        super(parent, "AgosAlert — Login", 420, 540);
        this.authService = authService;

        addBrand();
        addHeading("Welcome back", "Sign in to continue");
        addField("Username", AuthKit.field(userField));
        addField("Password", AuthKit.passwordField(passField));
        addField("Select role", roleToggle);
        content.add(status);
        content.add(Box.createVerticalGlue());

        GlassButton btnLogin = new GlassButton("Login");
        GlassButton btnCreate = new GlassButton("Create Account");
        btnLogin.addActionListener(e -> attemptLogin());
        btnCreate.addActionListener(e -> {
            openRegisterRequested = true;
            dispose();
        });
        content.add(AuthKit.buttonRow(btnLogin, btnCreate));

        // Enter = Login
        getRootPane().setDefaultButton(btnLogin);

        if (prefillUsername != null && !prefillUsername.isEmpty()) {
            userField.setText(prefillUsername);
            addWindowListener(new java.awt.event.WindowAdapter() {
                @Override public void windowOpened(java.awt.event.WindowEvent e) { passField.requestFocusInWindow(); }
            });
        }
        setLocationRelativeTo(parent);
    }

    private void attemptLogin() {
        if (getUsername().isEmpty() || getPassword().isEmpty()) {
            AuthKit.showStatus(status, "Enter your username and password.", false);
            return;
        }
        User user = authService.login(getUsername(), getPassword(), roleToggle.getRole());
        if (user != null) {
            loggedInUser = user;
            dispose();
        } else {
            AuthKit.showStatus(status, "Invalid credentials or wrong role selected.", false);
            passField.setText("");
            passField.requestFocusInWindow();
        }
    }

    public String getUsername() { return userField.getText().trim(); }
    public String getPassword() { return new String(passField.getPassword()); }
    public User getLoggedInUser() { return loggedInUser; }
    public boolean isOpenRegisterRequested() { return openRegisterRequested; }
}
