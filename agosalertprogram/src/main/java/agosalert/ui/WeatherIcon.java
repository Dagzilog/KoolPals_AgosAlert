package agosalert.ui;

import java.awt.*;
import java.awt.geom.*;

/** Vector weather icons drawn with Java2D (no image files, no emoji-font issues). */
public final class WeatherIcon {
    private static final Color SUN = new Color(253, 224, 71);
    private static final Color MOON = new Color(226, 232, 240);
    private static final Color CLOUD = new Color(255, 255, 255, 245);
    private static final Color CLOUD_DARK = new Color(203, 213, 225, 245);
    private static final Color DROP = new Color(147, 197, 253);

    private WeatherIcon() {}

    public static void paint(Graphics2D g0, int code, boolean day, int x, int y, int size) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(x, y);
        double s = size;

        boolean rain = (code >= 51 && code <= 67) || (code >= 80 && code <= 82);
        boolean storm = code >= 95;
        boolean snow = (code >= 71 && code <= 77) || code == 85 || code == 86;
        boolean fog = code == 45 || code == 48;
        boolean overcast = code == 3;
        boolean partly = code == 2 || code == 1;

        if (code < 0) {                       // unknown/offline
            cloud(g, s, 0, 0.05, CLOUD_DARK);
            g.setColor(new Color(255, 255, 255, 220));
            g.setFont(new Font("SansSerif", Font.BOLD, (int) (s * 0.3)));
            g.drawString("?", (int) (s * 0.44), (int) (s * 0.82));
        } else if (code == 0) {
            celestial(g, s, day, 0.5, 0.5, 0.26);
        } else if (partly) {
            celestial(g, s, day, 0.38, 0.36, 0.2);
            cloud(g, s, 0.05, 0.12, CLOUD);
        } else {
            cloud(g, s, 0, 0.0, (overcast || rain || storm || fog) ? CLOUD_DARK : CLOUD);
            if (rain) {
                g.setColor(DROP);
                g.setStroke(new BasicStroke((float) (s * 0.045), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int n = code >= 63 || code >= 80 ? 4 : 3;
                for (int i = 0; i < n; i++) {
                    double dx = s * (0.3 + i * (0.4 / (n - 1)));
                    g.draw(new Line2D.Double(dx, s * 0.72, dx - s * 0.05, s * 0.88));
                }
            } else if (storm) {
                Path2D bolt = new Path2D.Double();
                bolt.moveTo(s * 0.54, s * 0.58);
                bolt.lineTo(s * 0.40, s * 0.80);
                bolt.lineTo(s * 0.50, s * 0.80);
                bolt.lineTo(s * 0.44, s * 0.97);
                bolt.lineTo(s * 0.64, s * 0.72);
                bolt.lineTo(s * 0.53, s * 0.72);
                bolt.lineTo(s * 0.60, s * 0.58);
                bolt.closePath();
                g.setColor(SUN);
                g.fill(bolt);
            } else if (snow) {
                g.setColor(Color.WHITE);
                for (int i = 0; i < 3; i++) {
                    g.fill(new Ellipse2D.Double(s * (0.3 + i * 0.2), s * (0.76 + (i % 2) * 0.08), s * 0.07, s * 0.07));
                }
            } else if (fog) {
                g.setColor(new Color(255, 255, 255, 190));
                g.setStroke(new BasicStroke((float) (s * 0.045), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(s * 0.22, s * 0.78, s * 0.78, s * 0.78));
                g.draw(new Line2D.Double(s * 0.32, s * 0.9, s * 0.68, s * 0.9));
            }
        }
        g.dispose();
    }

    private static void celestial(Graphics2D g, double s, boolean day, double cx, double cy, double r) {
        if (day) {
            g.setColor(new Color(253, 224, 71, 70));
            g.fill(new Ellipse2D.Double(s * (cx - r * 1.55), s * (cy - r * 1.55), s * r * 3.1, s * r * 3.1));
            g.setColor(SUN);
            g.setStroke(new BasicStroke((float) (s * 0.04), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < 8; i++) {
                double a = Math.toRadians(i * 45);
                g.draw(new Line2D.Double(
                        s * cx + Math.cos(a) * s * r * 1.25, s * cy + Math.sin(a) * s * r * 1.25,
                        s * cx + Math.cos(a) * s * r * 1.6, s * cy + Math.sin(a) * s * r * 1.6));
            }
            g.fill(new Ellipse2D.Double(s * (cx - r), s * (cy - r), s * r * 2, s * r * 2));
        } else {
            Area moon = new Area(new Ellipse2D.Double(s * (cx - r), s * (cy - r), s * r * 2, s * r * 2));
            moon.subtract(new Area(new Ellipse2D.Double(s * (cx - r * 0.45), s * (cy - r * 1.1), s * r * 1.8, s * r * 1.8)));
            g.setColor(MOON);
            g.fill(moon);
        }
    }

    private static void cloud(Graphics2D g, double s, double ox, double oy, Color c) {
        Area a = new Area();
        a.add(new Area(new Ellipse2D.Double(s * (ox + 0.14), s * (oy + 0.40), s * 0.34, s * 0.34)));
        a.add(new Area(new Ellipse2D.Double(s * (ox + 0.30), s * (oy + 0.24), s * 0.42, s * 0.42)));
        a.add(new Area(new Ellipse2D.Double(s * (ox + 0.52), s * (oy + 0.40), s * 0.32, s * 0.34)));
        a.add(new Area(new RoundRectangle2D.Double(s * (ox + 0.24), s * (oy + 0.50), s * 0.50, s * 0.24, s * 0.2, s * 0.2)));
        g.setColor(new Color(0, 0, 0, 30));
        g.fill(AffineTransform.getTranslateInstance(0, s * 0.02).createTransformedShape(a));
        g.setColor(c);
        g.fill(a);
    }
}
