package agosalert.ui;

import agosalert.service.AuthService;

import javax.swing.*;
import java.awt.*;

/** "Create account" screen, same glass look as the login screen. */
public class RegisterDialog extends AuthKit.GlassDialog {
    private final JTextField userField = new JTextField();
    private final JPasswordField passField = new JPasswordField();
    private final JPasswordField confirmField = new JPasswordField();
    private final AuthKit.RoleToggle roleToggle = new AuthKit.RoleToggle();
    private final JLabel status = AuthKit.statusLabel();
    private final AuthService authService;
    private final GlassButton btnRegister = new GlassButton("Register");

    private boolean registeredSuccessfully;
    private String registeredUsername;

    public RegisterDialog(Frame parent, AuthService authService) {
        super(parent, "AgosAlert — Create Account", 420, 640);
        this.authService = authService;

        addBrand();
        addHeading("Create account", "Join AgosAlert in a few seconds");
        addField("Username (4-20 characters)", AuthKit.field(userField));
        addField("Password", AuthKit.passwordField(passField));
        addField("Confirm password", AuthKit.passwordField(confirmField));
        addField("Account role", roleToggle);
        content.add(status);
        content.add(Box.createVerticalGlue());

        GlassButton btnBack = new GlassButton("Back to Login");
        btnRegister.addActionListener(e -> attemptRegister());
        btnBack.addActionListener(e -> dispose());
        content.add(AuthKit.buttonRow(btnRegister, btnBack));

        getRootPane().setDefaultButton(btnRegister);
        setLocationRelativeTo(parent);
    }

    private void attemptRegister() {
        if (!getPassword().equals(new String(confirmField.getPassword()))) {
            AuthKit.showStatus(status, "Passwords do not match.", false);
            return;
        }
        String result = authService.register(getUsername(), getPassword(), roleToggle.getRole());
        if ("SUCCESS".equals(result)) {
            registeredSuccessfully = true;
            registeredUsername = getUsername();
            btnRegister.setEnabled(false);
            AuthKit.showStatus(status, "Account created! Taking you to sign in…", true);
            javax.swing.Timer t = new javax.swing.Timer(900, e -> dispose());
            t.setRepeats(false);
            t.start();
        } else {
            AuthKit.showStatus(status, result, false);
        }
    }

    public String getUsername() { return userField.getText().trim(); }
    public String getPassword() { return new String(passField.getPassword()); }
    public boolean isRegisteredSuccessfully() { return registeredSuccessfully; }
    public String getRegisteredUsername() { return registeredUsername; }
}
