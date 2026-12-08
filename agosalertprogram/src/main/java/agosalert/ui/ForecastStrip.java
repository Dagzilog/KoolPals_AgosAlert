package agosalert.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** Horizontal strip of small forecast cells (used for the hourly and the 5-day rows). */
public class ForecastStrip extends JComponent {
    public record Cell(String top, int code, boolean day, String mid, String bottom) {}

    private List<Cell> cells = new ArrayList<>();

    public ForecastStrip() {
        setOpaque(false);
        setPreferredSize(new Dimension(300, 92));
        setMinimumSize(new Dimension(200, 92));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 92));
    }

    public void setCells(List<Cell> cells) {
        this.cells = cells;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();

        g.setColor(new Color(255, 255, 255, 34));
        g.fill(new RoundRectangle2D.Float(0, 0, w, h, 18, 18));

        if (cells.isEmpty()) {
            g.setColor(new Color(255, 255, 255, 170));
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            String m = "No forecast data";
            g.drawString(m, (w - g.getFontMetrics().stringWidth(m)) / 2, h / 2 + 4);
            g.dispose();
            return;
        }

        int n = cells.size();
        float cw = (float) w / n;
        for (int i = 0; i < n; i++) {
            Cell c = cells.get(i);
            int cx = Math.round(cw * i + cw / 2);

            if (i == 0) {   // highlight first cell ("Now" / "Today")
                g.setColor(new Color(255, 255, 255, 38));
                g.fill(new RoundRectangle2D.Float(cw * i + 4, 4, cw - 8, h - 8, 14, 14));
            }
            center(g, c.top, cx, 17, new Font("SansSerif", Font.BOLD, 11), new Color(255, 255, 255, 200));
            WeatherIcon.paint(g, c.code, c.day, cx - 15, 20, 30);
            center(g, c.mid, cx, 63, new Font("SansSerif", Font.BOLD, 13), Color.WHITE);
            center(g, c.bottom, cx, 80, new Font("SansSerif", Font.PLAIN, 10), new Color(186, 230, 253));
        }
        g.dispose();
    }

    private static void center(Graphics2D g, String s, int cx, int y, Font f, Color col) {
        g.setFont(f);
        g.setColor(col);
        g.drawString(s, cx - g.getFontMetrics().stringWidth(s) / 2, y);
    }
}
