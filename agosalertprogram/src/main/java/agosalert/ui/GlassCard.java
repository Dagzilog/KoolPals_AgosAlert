package agosalert.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** Frosted-glass stat card that keeps the original "label + value + coloured accent bar" look. */
public class GlassCard extends JPanel {
    private final Color accent;
    private final JLabel value = new JLabel("--");

    public GlassCard(String label, Color accent) {
        super(new BorderLayout(0, 2));
        this.accent = accent;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 12));

        JLabel name = new JLabel(label.toUpperCase());
        name.setFont(new Font("SansSerif", Font.BOLD, 10));
        name.setForeground(new Color(255, 255, 255, 190));

        value.setFont(new Font("SansSerif", Font.BOLD, 17));
        value.setForeground(Color.WHITE);

        add(name, BorderLayout.NORTH);
        add(value, BorderLayout.CENTER);
    }

    public void setValue(String text) { value.setText(text); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        g.setColor(new Color(255, 255, 255, 42));
        g.fill(new RoundRectangle2D.Float(0, 0, w, h, 18, 18));
        g.setColor(new Color(255, 255, 255, 60));
        g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, 18, 18));
        g.setColor(accent);
        g.fill(new RoundRectangle2D.Float(7, 10, 4, h - 20, 4, 4));
        g.dispose();
        super.paintComponent(g0);
    }
}
