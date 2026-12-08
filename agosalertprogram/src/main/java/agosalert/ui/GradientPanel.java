package agosalert.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** Rounded panel whose gradient smoothly FADES to the next weather theme. */
public class GradientPanel extends JPanel {
    private Color[] from = colors(WeatherTheme.NEUTRAL);
    private Color[] to = from;
    private float t = 1f;
    private final javax.swing.Timer fade;
    private int arc = 28;

    public GradientPanel() {
        setOpaque(false);
        fade = new javax.swing.Timer(16, e -> {
            t = Math.min(1f, t + 0.04f);
            repaint();
            if (t >= 1f) ((javax.swing.Timer) e.getSource()).stop();
        });
    }

    /** Corner radius of the card (default 28). */
    public void setArc(int arc) { this.arc = arc; repaint(); }

    private static Color[] colors(WeatherTheme th) { return new Color[]{th.top, th.mid, th.bottom}; }

    private Color[] current() {
        Color[] c = new Color[3];
        for (int i = 0; i < 3; i++) c[i] = lerp(from[i], to[i], t);
        return c;
    }

    public void setTheme(WeatherTheme theme) {
        from = current();
        to = colors(theme);
        t = 0f;
        fade.restart();
    }

    private static Color lerp(Color a, Color b, float k) {
        return new Color(
                (int) (a.getRed() + (b.getRed() - a.getRed()) * k),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * k),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * k));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        Color[] c = current();

        g.setClip(new RoundRectangle2D.Float(0, 0, w, h, arc, arc));
        g.setPaint(new LinearGradientPaint(0, 0, 0, h, new float[]{0f, 0.5f, 1f}, c));
        g.fillRect(0, 0, w, h);

        // soft light bloom, top-right
        g.setPaint(new RadialGradientPaint(w * 0.85f, h * 0.05f, Math.max(w, h) * 0.6f,
                new float[]{0f, 1f}, new Color[]{new Color(255, 255, 255, 70), new Color(255, 255, 255, 0)}));
        g.fillRect(0, 0, w, h);

        // slight darkening at the bottom keeps white text readable on light gradients
        g.setPaint(new GradientPaint(0, h * 0.55f, new Color(0, 0, 0, 0), 0, h, new Color(0, 0, 0, 45)));
        g.fillRect(0, 0, w, h);
        g.dispose();
        super.paintComponent(g0);
    }
}
