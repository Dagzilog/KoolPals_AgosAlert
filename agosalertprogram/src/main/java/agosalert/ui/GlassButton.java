package agosalert.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** Rounded translucent button that fits the gradient cards. */
public class GlassButton extends JButton {

    private boolean selectedLook;

    public GlassButton(String text) {
        super(text);
        setFont(new Font("SansSerif", Font.BOLD, 13));
        setForeground(Color.WHITE);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    /** Brighter fill, used for the active chip in a group. */
    public void setSelectedLook(boolean on) {
        selectedLook = on;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int a = !isEnabled() ? 30 : getModel().isPressed() ? 85 : getModel().isRollover() ? 70 : 52;
        if (selectedLook) a = Math.max(a, 105);
        g.setColor(new Color(255, 255, 255, a));
        g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
        g.setColor(new Color(255, 255, 255, selectedLook ? 190 : 110));
        g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 20, 20));
        g.dispose();
        super.paintComponent(g0);
    }
}
