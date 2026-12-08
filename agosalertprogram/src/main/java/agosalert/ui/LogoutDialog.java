package agosalert.ui;

import javax.swing.*;
import java.awt.*;

/** Small glass confirmation shown before signing out. */
public class LogoutDialog extends AuthKit.GlassDialog {
    private boolean confirmed;

    private LogoutDialog(Frame parent, String username) {
        super(parent, "AgosAlert — Log out", 380, 330);

        addBrand();
        addHeading("Log out?", username == null || username.isEmpty()
                ? "You'll return to the sign-in screen."
                : username + ", you'll return to the sign-in screen.");
        content.add(Box.createVerticalGlue());

        GlassButton stay = new GlassButton("Stay");
        GlassButton out = new GlassButton("Log out");
        stay.addActionListener(e -> dispose());
        out.addActionListener(e -> {
            confirmed = true;
            dispose();
        });
        content.add(AuthKit.buttonRow(out, stay));
        getRootPane().setDefaultButton(out);
        setLocationRelativeTo(parent);
    }

    /** Shows the dialog and returns true if the user chose to log out. */
    public static boolean confirm(Frame parent, String username) {
        LogoutDialog d = new LogoutDialog(parent, username);
        d.setVisible(true);
        return d.confirmed;
    }
}
