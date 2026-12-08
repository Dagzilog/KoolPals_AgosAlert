package agosalert.ui;

import agosalert.model.WeatherData;
import agosalert.service.AlertEngine;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalTime;

/** 24-hour view of the selected day: temperature line + chance-of-rain bars. */
public class HourlyChart extends JComponent {

    private WeatherData.WeekDay day;
    private boolean isToday;

    public HourlyChart() {
        setOpaque(false);
        setPreferredSize(new Dimension(500, 176));
        setMinimumSize(new Dimension(300, 176));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 176));
    }

    public void setDay(WeatherData.WeekDay day, boolean isToday) {
        this.day = day;
        this.isToday = isToday;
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

        if (day == null) { g.dispose(); return; }

        g.setFont(new Font("SansSerif", Font.BOLD, 11));
        g.setColor(new Color(255, 255, 255, 215));
        g.drawString("Hourly temperature & rain chance", 14, 20);

        int left = 38, right = w - 16, top = 34, bottom = h - 26;
        double min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
        for (double t : day.hourlyTemp()) {
            if (Double.isNaN(t)) continue;
            min = Math.min(min, t);
            max = Math.max(max, t);
        }
        if (min > max) { g.dispose(); return; }
        min = Math.floor(min - 1);
        max = Math.ceil(max + 1);

        // rain bars (behind the line)
        double slot = (right - left) / 24.0;
        for (int i = 0; i < 24; i++) {
            int p = day.hourlyRain()[i];
            if (p <= 0) continue;
            int bh = (int) ((bottom - top) * 0.55 * p / 100.0);
            g.setColor(new Color(147, 197, 253, 150));
            g.fill(new RoundRectangle2D.Double(left + i * slot + slot * 0.18, bottom - bh, slot * 0.64, bh, 5, 5));
        }

        // grid + y labels
        g.setStroke(new BasicStroke(1f));
        g.setFont(new Font("SansSerif", Font.PLAIN, 10));
        for (int k = 0; k <= 2; k++) {
            int y = top + (bottom - top) * k / 2;
            g.setColor(new Color(255, 255, 255, 40));
            g.drawLine(left, y, right, y);
            double val = max - (max - min) * k / 2;
            g.setColor(new Color(255, 255, 255, 190));
            g.drawString(Math.round(val) + "°", 8, y + 4);
        }

        // temperature line
        Path2D line = new Path2D.Double();
        boolean started = false;
        double[] xs = new double[24], ys = new double[24];
        for (int i = 0; i < 24; i++) {
            double t = day.hourlyTemp()[i];
            xs[i] = left + i * slot + slot / 2;
            ys[i] = Double.isNaN(t) ? Double.NaN : bottom - (t - min) / (max - min) * (bottom - top);
            if (Double.isNaN(ys[i])) continue;
            if (!started) { line.moveTo(xs[i], ys[i]); started = true; } else line.lineTo(xs[i], ys[i]);
        }
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(253, 224, 71));
        g.draw(line);
        g.setColor(Color.WHITE);
        for (int i = 0; i < 24; i += 3) {
            if (!Double.isNaN(ys[i])) g.fillOval((int) xs[i] - 3, (int) ys[i] - 3, 7, 7);
        }

        // hottest hour label
        int hot = 0;
        for (int i = 1; i < 24; i++) if (day.hourlyTemp()[i] > day.hourlyTemp()[hot]) hot = i;
        if (!Double.isNaN(ys[hot])) {
            String t = Math.round(day.hourlyTemp()[hot]) + "°";
            g.setFont(new Font("SansSerif", Font.BOLD, 11));
            g.setColor(Color.WHITE);
            g.drawString(t, (int) xs[hot] - g.getFontMetrics().stringWidth(t) / 2, (int) ys[hot] - 8);
        }

        // "now" marker
        if (isToday) {
            int nowH = LocalTime.now().getHour();
            double nx = left + nowH * slot + slot / 2;
            g.setColor(new Color(255, 255, 255, 150));
            g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, new float[]{4f, 4f}, 0f));
            g.drawLine((int) nx, top - 4, (int) nx, bottom);
        }

        // x labels every 3 hours
        g.setFont(new Font("SansSerif", Font.PLAIN, 10));
        g.setColor(new Color(255, 255, 255, 200));
        for (int i = 0; i < 24; i += 3) {
            String t = AlertEngine.hourLabel(i);
            g.drawString(t, (int) (left + i * slot + slot / 2) - g.getFontMetrics().stringWidth(t) / 2, h - 8);
        }
        g.dispose();
    }
}
