package agosalert.ui;

import agosalert.model.WeatherAlert.Level;
import agosalert.model.WeatherData;
import agosalert.service.AlertEngine;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

/** Seven clickable day cells (the weekly calendar). A coloured top strip shows each day's alert level. */
public class WeekCalendar extends JComponent {

    private List<WeatherData.WeekDay> days = new ArrayList<>();
    private int selected = 0, hover = -1;
    private IntConsumer onSelect = i -> {};

    public WeekCalendar() {
        setOpaque(false);
        setPreferredSize(new Dimension(500, 164));
        setMinimumSize(new Dimension(300, 164));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 164));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int i = indexAt(e.getX());
                if (i >= 0) { selected = i; repaint(); onSelect.accept(i); }
            }
            @Override public void mouseExited(MouseEvent e) { hover = -1; repaint(); }
        });
        addMouseMotionListener(new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                int i = indexAt(e.getX());
                if (i != hover) { hover = i; repaint(); }
            }
        });
    }

    public void setOnSelect(IntConsumer c) { this.onSelect = c; }

    public void setDays(List<WeatherData.WeekDay> days) {
        this.days = days;
        if (selected >= days.size()) selected = 0;
        repaint();
    }

    public int getSelected() { return selected; }

    private int indexAt(int x) {
        if (days.isEmpty()) return -1;
        int i = (int) (x / ((double) getWidth() / days.size()));
        return i >= 0 && i < days.size() ? i : -1;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();

        if (days.isEmpty()) {
            g.setColor(new Color(255, 255, 255, 34));
            g.fill(new RoundRectangle2D.Float(0, 0, w, h, 18, 18));
            g.setColor(new Color(255, 255, 255, 170));
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            String m = "No weekly forecast yet";
            g.drawString(m, (w - g.getFontMetrics().stringWidth(m)) / 2, h / 2 + 4);
            g.dispose();
            return;
        }

        int n = days.size();
        float gap = 6f;
        float cw = (w - gap * (n - 1)) / n;
        for (int i = 0; i < n; i++) {
            WeatherData.WeekDay d = days.get(i);
            float x = i * (cw + gap);
            int cx = Math.round(x + cw / 2);
            Level lv = AlertEngine.dayLevel(d);
            boolean sel = i == selected;

            g.setColor(new Color(255, 255, 255, sel ? 78 : i == hover ? 52 : 34));
            g.fill(new RoundRectangle2D.Float(x, 0, cw, h, 18, 18));
            g.setColor(new Color(255, 255, 255, sel ? 200 : 70));
            g.setStroke(new BasicStroke(sel ? 2f : 1f));
            g.draw(new RoundRectangle2D.Float(x + 0.5f, 0.5f, cw - 1, h - 1, 18, 18));

            // alert strip
            Shape oldClip = g.getClip();
            g.clip(new RoundRectangle2D.Float(x, 0, cw, h, 18, 18));
            g.setColor(lv == Level.NORMAL ? new Color(255, 255, 255, 60) : AlertStyle.color(lv));
            g.fillRect(Math.round(x), 0, Math.round(cw), 7);
            g.setClip(oldClip);

            String dow = i == 0 ? "TODAY" : d.date().getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.US).toUpperCase();
            center(g, dow, cx, 25, new Font("SansSerif", Font.BOLD, 11), new Color(255, 255, 255, 215));
            center(g, String.valueOf(d.date().getDayOfMonth()), cx, 50, new Font("SansSerif", Font.BOLD, 22), Color.WHITE);
            WeatherIcon.paint(g, d.weatherCode(), true, cx - 17, 56, 34);
            center(g, Math.round(d.tempMax()) + "° / " + Math.round(d.tempMin()) + "°", cx, 108,
                    new Font("SansSerif", Font.BOLD, 12), Color.WHITE);
            center(g, d.rainChance() + "% rain", cx, 124, new Font("SansSerif", Font.PLAIN, 10), new Color(186, 230, 253));

            if (lv != Level.NORMAL) {      // small level chip
                String t = lv == Level.RED ? "RED" : lv == Level.ORANGE ? "ORANGE" : "YELLOW";
                g.setFont(new Font("SansSerif", Font.BOLD, 9));
                int tw = g.getFontMetrics().stringWidth(t) + 12;
                g.setColor(AlertStyle.color(lv));
                g.fill(new RoundRectangle2D.Float(cx - tw / 2f, h - 27, tw, 16, 10, 10));
                g.setColor(AlertStyle.onColor(lv));
                g.drawString(t, cx - tw / 2 + 6, h - 15);
            }
        }
        g.dispose();
    }

    private static void center(Graphics2D g, String s, int cx, int y, Font f, Color c) {
        g.setFont(f);
        g.setColor(c);
        g.drawString(s, cx - g.getFontMetrics().stringWidth(s) / 2, y);
    }
}
