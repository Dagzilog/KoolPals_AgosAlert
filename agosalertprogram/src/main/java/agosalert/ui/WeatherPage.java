package agosalert.ui;

import agosalert.model.AdminReport;
import agosalert.model.WeatherAlert;
import agosalert.model.WeatherAlert.Level;
import agosalert.model.WeatherData;
import agosalert.repository.ReportRepository;
import agosalert.repository.WeatherRepository;
import agosalert.service.AlertEngine;
import agosalert.service.WeatherService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Weather page: live conditions + alert status + advisory board on the left,
 * weekly calendar with a written report for the selected day on the right.
 */
public class WeatherPage extends JPanel {

    private static final Color PAGE_BG = new Color(224, 242, 254);

    private final WeatherService service;
    private final ReportRepository reportRepository;
    private final boolean isAdmin;
    private final String currentUsername;

    private final GradientPanel leftCard = new GradientPanel();
    private final GradientPanel rightCard = new GradientPanel();

    // left
    private final JLabel updated = UiKit.label("Loading...", Font.PLAIN, 11, new Color(255, 255, 255, 200));
    private final JLabel place = UiKit.label(" ", Font.PLAIN, 13, new Color(255, 255, 255, 220));
    private final JLabel temp = UiKit.label("--°", Font.BOLD, 54, Color.WHITE);
    private final JLabel condition = UiKit.label("Loading...", Font.BOLD, 18, Color.WHITE);
    private final JLabel feels = UiKit.label(" ", Font.PLAIN, 12, new Color(255, 255, 255, 210));
    private final CurrentIcon icon = new CurrentIcon();
    private final StatusBanner banner = new StatusBanner();
    private final JPanel advisoryHolder = new JPanel();
    private final GlassCard feelsCard = new GlassCard("Feels Like", new Color(251, 146, 60));
    private final GlassCard heatCard = new GlassCard("Heat Index", new Color(239, 68, 68));
    private final GlassCard humidityCard = new GlassCard("Humidity", new Color(14, 165, 233));
    private final GlassCard windCard = new GlassCard("Wind", new Color(148, 163, 184));
    private final GlassCard pressureCard = new GlassCard("Pressure", new Color(167, 139, 250));
    private final GlassCard rainCard = new GlassCard("Rainfall Now", new Color(45, 212, 191));
    private final GlassButton refresh = new GlassButton("Refresh Weather Report");

    // right
    private final JLabel weekRange = UiKit.label(" ", Font.PLAIN, 12, new Color(255, 255, 255, 215));
    private final WeekCalendar calendar = new WeekCalendar();
    private final JLabel dayTitle = UiKit.label(" ", Font.BOLD, 17, Color.WHITE);
    private final JLabel dayChip = new JLabel(" ");
    private final GlassButton manageReportsBtn = new GlassButton("Edit Reports");
    private final JTextArea report = new JTextArea();
    private final GlassCard dRain = new GlassCard("Chance of Rain", new Color(96, 165, 250));
    private final GlassCard dMm = new GlassCard("Expected Rain", new Color(45, 212, 191));
    private final GlassCard dWind = new GlassCard("Max Wind", new Color(148, 163, 184));
    private final GlassCard dUv = new GlassCard("UV Index", new Color(250, 204, 21));
    private final GlassCard dRise = new GlassCard("Sunrise", new Color(251, 146, 60));
    private final GlassCard dSet = new GlassCard("Sunset", new Color(244, 114, 182));
    private final HourlyChart chart = new HourlyChart();

    private WeatherData data;
    private SwingWorker<WeatherData, Void> loader;

    public WeatherPage(WeatherService service) {
        this(service, null, false, "");
    }

    public WeatherPage(WeatherService service, ReportRepository reportRepository,
                       boolean isAdmin, String currentUsername) {
        super(new GridBagLayout());
        this.service = service;
        this.reportRepository = reportRepository;
        this.isAdmin = isAdmin;
        this.currentUsername = currentUsername == null ? "" : currentUsername;

        setBackground(PAGE_BG);
        setBorder(new EmptyBorder(18, 18, 18, 18));

        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.BOTH;
        gc.weighty = 1;
        gc.insets = new Insets(0, 0, 0, 9);
        gc.gridx = 0; gc.weightx = 0.40;
        add(buildLeft(), gc);
        gc.insets = new Insets(0, 9, 0, 0);
        gc.gridx = 1; gc.weightx = 0.60;
        add(buildRight(), gc);

        calendar.setOnSelect(this::showDay);
        refresh.addActionListener(e -> reload());
        manageReportsBtn.setVisible(this.isAdmin && this.reportRepository != null);
        manageReportsBtn.addActionListener(e -> openReportEditor());

        // follow the shared weather state (same gradient as dashboard + flyout)
        AppState.addListener((d, theme, alerts) -> {
            leftCard.setTheme(theme);
            rightCard.setTheme(theme);
            if (d != null) render(d, alerts);
        }, true);
        if (AppState.latest() == null) reload();   // opened before the dashboard finished loading
    }

    public void refreshSelectedDay() {
        if (data != null && !data.getWeek().isEmpty()) {
            showDay(calendar.getSelected());
        }
    }

    private void openReportEditor() {
        if (reportRepository == null) return;
        LocalDate selectedDate = (data != null && !data.getWeek().isEmpty())
                ? data.getWeek().get(calendar.getSelected()).date()
                : LocalDate.now();
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        if (AdminReportsDialog.open(owner, reportRepository, currentUsername, selectedDate)) {
            refreshSelectedDay();
        }
    }

    // ------------------------------------------------------------------ layout

    private JComponent buildLeft() {
        leftCard.setLayout(new BorderLayout());
        leftCard.setBorder(new EmptyBorder(18, 20, 16, 14));

        UiKit.VPanel col = new UiKit.VPanel();

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        header.add(UiKit.label("Weather Report", Font.BOLD, 19, Color.WHITE), BorderLayout.WEST);
        header.add(updated, BorderLayout.EAST);
        col.add(UiKit.left(header));
        col.add(Box.createVerticalStrut(2));
        col.add(UiKit.left(place));
        col.add(Box.createVerticalStrut(8));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(UiKit.left(temp));
        text.add(UiKit.left(condition));
        text.add(UiKit.left(feels));
        JPanel hero = new JPanel(new BorderLayout(12, 0));
        hero.setOpaque(false);
        hero.add(icon, BorderLayout.WEST);
        hero.add(text, BorderLayout.CENTER);
        hero.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));
        col.add(UiKit.left(hero));
        col.add(Box.createVerticalStrut(10));

        col.add(UiKit.left(banner));

        col.add(UiKit.section("ADVISORY BOARD"));
        advisoryHolder.setOpaque(false);
        advisoryHolder.setLayout(new BoxLayout(advisoryHolder, BoxLayout.Y_AXIS));
        col.add(UiKit.left(advisoryHolder));

        col.add(UiKit.section("CONDITIONS NOW"));
        JPanel grid = new JPanel(new GridLayout(2, 3, 8, 8));
        grid.setOpaque(false);
        for (GlassCard c : new GlassCard[]{feelsCard, heatCard, humidityCard, windCard, pressureCard, rainCard}) grid.add(c);
        grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
        col.add(UiKit.left(grid));
        col.add(Box.createVerticalStrut(12));

        refresh.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        col.add(UiKit.left(refresh));

        leftCard.add(UiKit.scroll(col), BorderLayout.CENTER);
        return leftCard;
    }

    private JComponent buildRight() {
        rightCard.setLayout(new BorderLayout());
        rightCard.setBorder(new EmptyBorder(18, 20, 16, 14));

        UiKit.VPanel col = new UiKit.VPanel();

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        header.add(UiKit.label("Weekly Calendar", Font.BOLD, 19, Color.WHITE), BorderLayout.WEST);
        header.add(weekRange, BorderLayout.EAST);
        col.add(UiKit.left(header));
        col.add(Box.createVerticalStrut(10));
        col.add(UiKit.left(calendar));

        col.add(UiKit.section("DAILY REPORT"));
        JPanel dh = new JPanel(new BorderLayout(10, 0));
        dh.setOpaque(false);
        dh.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        dh.add(dayTitle, BorderLayout.WEST);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        rightControls.setOpaque(false);
        dayChip.setFont(new Font("SansSerif", Font.BOLD, 11));
        dayChip.setOpaque(true);
        rightControls.add(dayChip);
        manageReportsBtn.setFont(new Font("SansSerif", Font.BOLD, 11));
        manageReportsBtn.setPreferredSize(new Dimension(112, 26));
        rightControls.add(manageReportsBtn);
        dh.add(rightControls, BorderLayout.EAST);
        col.add(UiKit.left(dh));
        col.add(Box.createVerticalStrut(6));

        report.setOpaque(false);
        report.setEditable(false);
        report.setFocusable(false);
        report.setLineWrap(true);
        report.setWrapStyleWord(true);
        report.setForeground(Color.WHITE);
        report.setFont(new Font("SansSerif", Font.PLAIN, 13));
        JPanel reportBox = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(255, 255, 255, 34));
                g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 18, 18));
                g.dispose();
            }
        };
        reportBox.setOpaque(false);
        reportBox.setBorder(new EmptyBorder(10, 14, 10, 14));
        reportBox.add(report, BorderLayout.CENTER);
        reportBox.setPreferredSize(new Dimension(300, 104));
        reportBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 104));
        col.add(UiKit.left(reportBox));
        col.add(Box.createVerticalStrut(8));

        JPanel grid = new JPanel(new GridLayout(2, 3, 8, 8));
        grid.setOpaque(false);
        for (GlassCard c : new GlassCard[]{dRain, dMm, dWind, dUv, dRise, dSet}) grid.add(c);
        grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
        col.add(UiKit.left(grid));
        col.add(Box.createVerticalStrut(8));
        col.add(UiKit.left(chart));

        rightCard.add(UiKit.scroll(col), BorderLayout.CENTER);
        return rightCard;
    }

    // ------------------------------------------------------------------ data

    private void reload() {
        if (loader != null && !loader.isDone()) return;
        refresh.setEnabled(false);
        refresh.setText("Fetching...");
        updated.setText("Updating...");
        loader = new SwingWorker<>() {
            @Override protected WeatherData doInBackground() { return service.getWeatherData(true); }
            @Override protected void done() {
                try {
                    AppState.publish(get());       // listeners (incl. this page) re-render
                } catch (Exception e) {
                    updated.setText("Update failed");
                } finally {
                    refresh.setEnabled(true);
                    refresh.setText("Refresh Weather Report");
                }
            }
        };
        loader.execute();
    }

    private void render(WeatherData d, List<WeatherAlert> alerts) {
        this.data = d;
        boolean offline = d.getStatus() == WeatherData.Status.OFFLINE;

        place.setText(d.getLocation());
        temp.setText(offline ? "--°" : Math.round(d.getTemperature()) + "°");
        condition.setText(d.getCondition());
        feels.setText(offline ? "Check your internet connection"
                : String.format(Locale.US, "Feels like %d°C", Math.round(d.getFeelsLike())));
        icon.set(d.getWeatherCode(), d.isDay());
        switch (d.getStatus()) {
            case LIVE -> updated.setText("● Live  •  Updated " + d.getUpdatedAt());
            case CACHED -> updated.setText("○ Offline  •  Last data " + d.getUpdatedAt());
            default -> updated.setText("○ Offline");
        }

        banner.set(alerts, d.getLocation());
        advisoryHolder.removeAll();
        if (alerts.isEmpty()) {
            JLabel none = UiKit.label("No live data to evaluate advisories.", Font.PLAIN, 12, new Color(255, 255, 255, 200));
            none.setBorder(new EmptyBorder(6, 4, 6, 0));
            advisoryHolder.add(UiKit.left(none));
        } else {
            for (WeatherAlert a : alerts) {
                AdvisoryRow r = new AdvisoryRow(a);
                advisoryHolder.add(UiKit.left(r));
                advisoryHolder.add(Box.createVerticalStrut(5));
            }
        }
        advisoryHolder.revalidate();

        double hi = AlertEngine.heatIndexC(d.getTemperature(), d.getHumidity());
        feelsCard.setValue(offline ? "--" : Math.round(d.getFeelsLike()) + "°C");
        heatCard.setValue(offline ? "--" : Math.round(hi) + "°C");
        humidityCard.setValue(offline ? "--" : d.getHumidity() + "%");
        windCard.setValue(offline ? "--" : shortWind(d.getWindSpeed()));
        pressureCard.setValue(offline ? "--" : Math.round(d.getPressure()) + " hPa");
        rainCard.setValue(offline ? "--" : String.format(Locale.US, "%.1f mm", d.getRainMm()));

        List<WeatherData.WeekDay> week = d.getWeek();
        calendar.setDays(week);
        if (week.isEmpty()) {
            weekRange.setText(" ");
            dayTitle.setText("No weekly forecast available");
            dayChip.setText(" ");
            report.setText("Connect to the internet and press Refresh to load the 7-day report.");
            chart.setDay(null, false);
            for (GlassCard c : new GlassCard[]{dRain, dMm, dWind, dUv, dRise, dSet}) c.setValue("--");
        } else {
            DateTimeFormatter f = DateTimeFormatter.ofPattern("MMM d", Locale.US);
            weekRange.setText(week.get(0).date().format(f) + " – " + week.get(week.size() - 1).date().format(f));
            showDay(calendar.getSelected());
        }
        leftCard.repaint();
    }

    /** "46.2 km/h SSW" -> "46 km/h" so it fits the small card. */
    private static String shortWind(String w) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^\\s*(\\d+(?:\\.\\d+)?)").matcher(w == null ? "" : w);
        return m.find() ? Math.round(Double.parseDouble(m.group(1))) + " km/h" : "--";
    }

    private void showDay(int i) {
        if (data == null || i < 0 || i >= data.getWeek().size()) return;
        WeatherData.WeekDay w = data.getWeek().get(i);
        Level lv = AlertEngine.dayLevel(w);
        String cond = WeatherRepository.describe(w.weatherCode());

        dayTitle.setText(w.date().format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.US)) + "  •  " + cond);
        dayChip.setText(lv == Level.NORMAL ? "  No advisory  " : "  " + lv.label + "  ");
        dayChip.setOpaque(true);
        dayChip.setBackground(lv == Level.NORMAL ? new Color(255, 255, 255, 60) : AlertStyle.color(lv));
        dayChip.setForeground(lv == Level.NORMAL ? Color.WHITE : AlertStyle.onColor(lv));

        StringBuilder fullReport = new StringBuilder(AlertEngine.dayReport(w, cond));
        if (reportRepository != null) {
            List<AdminReport> adminReports = reportRepository.forDate(w.date());
            if (!adminReports.isEmpty()) {
                fullReport.append("\n\n[Admin Weather Report]");
                for (AdminReport ar : adminReports) {
                    fullReport.append("\n• [").append(ar.level().label).append(" • ").append(ar.timeLabel()).append("] ")
                              .append(ar.title()).append(": ").append(ar.message())
                              .append(" (by ").append(ar.author()).append(")");
                }
            }
        }
        report.setText(fullReport.toString());

        dRain.setValue(w.rainChance() + "%");
        dMm.setValue(String.format(Locale.US, "%.1f mm", w.rainMm()));
        dWind.setValue(String.format(Locale.US, "%.0f km/h", w.windMax()));
        dUv.setValue(String.format(Locale.US, "%.0f", w.uvMax()));
        dRise.setValue(w.sunrise());
        dSet.setValue(w.sunset());
        chart.setDay(w, i == 0);
    }

    // ------------------------------------------------------------------ small components

    private static class CurrentIcon extends JComponent {
        private int code = -1;
        private boolean day = true;
        CurrentIcon() { setPreferredSize(new Dimension(80, 80)); }
        void set(int code, boolean day) { this.code = code; this.day = day; repaint(); }
        @Override protected void paintComponent(Graphics g) { WeatherIcon.paint((Graphics2D) g, code, day, 0, 0, 80); }
    }

    /** Big coloured banner: ALL CLEAR / YELLOW ADVISORY / ORANGE WARNING / RED ALERT. */
    private static class StatusBanner extends JComponent {
        private Level level = Level.NORMAL;
        private boolean hasData;
        private String title = "Loading...", sub = " ";
        private float pulse = 0;
        private boolean up = true;

        StatusBanner() {
            setPreferredSize(new Dimension(300, 64));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
            new javax.swing.Timer(60, e -> {
                if (!isShowing() || level.ordinal() < Level.ORANGE.ordinal()) return;
                pulse += up ? 0.08f : -0.08f;
                if (pulse >= 1) up = false;
                if (pulse <= 0) up = true;
                repaint();
            }).start();
        }

        void set(List<WeatherAlert> alerts, String loc) {
            hasData = !alerts.isEmpty();
            level = AlertEngine.highest(alerts);
            if (!hasData) { title = "NO LIVE DATA"; sub = "Advisories need a live weather reading."; repaint(); return; }
            title = switch (level) {
                case RED -> "RED ALERT";
                case ORANGE -> "ORANGE WARNING";
                case YELLOW -> "YELLOW ADVISORY";
                default -> "ALL CLEAR";
            };
            sub = "No active weather advisories for " + loc + ".";
            if (level != Level.NORMAL) {
                for (WeatherAlert a : alerts) if (a.level() == level) { sub = a.detail(); break; }
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            Color base = hasData ? AlertStyle.color(level) : new Color(148, 163, 184);
            Color on = hasData ? AlertStyle.onColor(level) : Color.WHITE;

            if (level.ordinal() >= Level.ORANGE.ordinal()) {       // soft pulsing glow for severe levels
                g.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), (int) (40 + 70 * pulse)));
                g.setStroke(new BasicStroke(6f));
                g.draw(new RoundRectangle2D.Float(3, 3, w - 6, h - 6, 22, 22));
            }
            g.setPaint(new GradientPaint(0, 0, base, w, 0, base.darker()));
            g.fill(new RoundRectangle2D.Float(0, 0, w, h, 20, 20));

            // icon
            g.setColor(new Color(255, 255, 255, 235));
            g.fillOval(14, h / 2 - 17, 34, 34);
            g.setColor(base.darker());
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (level == Level.NORMAL && hasData) {
                Path2D tick = new Path2D.Double();
                tick.moveTo(23, h / 2.0);
                tick.lineTo(29, h / 2.0 + 6);
                tick.lineTo(40, h / 2.0 - 6);
                g.draw(tick);
            } else {
                g.drawLine(31, h / 2 - 9, 31, h / 2 + 2);
                g.fillOval(29, h / 2 + 6, 5, 5);
            }

            g.setColor(on);
            g.setFont(new Font("SansSerif", Font.BOLD, 18));
            g.drawString(title, 60, h / 2 - 3);
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g.drawString(UiKit.ellipsize(sub, g.getFontMetrics(), w - 74), 60, h / 2 + 16);
            g.dispose();
        }
    }

    /** One line of the advisory board: category, short reason, level chip. */
    private static class AdvisoryRow extends JComponent {
        private final WeatherAlert alert;

        AdvisoryRow(WeatherAlert alert) {
            this.alert = alert;
            setPreferredSize(new Dimension(300, 40));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            Level lv = alert.level();

            g.setColor(new Color(255, 255, 255, lv == Level.NORMAL ? 34 : 56));
            g.fill(new RoundRectangle2D.Float(0, 0, w, h, 16, 16));
            g.setColor(AlertStyle.color(lv));
            g.fill(new RoundRectangle2D.Float(7, 9, 4, h - 18, 4, 4));

            // chip
            String chip = lv == Level.NORMAL ? "Normal" : lv.label;
            g.setFont(new Font("SansSerif", Font.BOLD, 10));
            int cw = g.getFontMetrics().stringWidth(chip) + 16;
            g.setColor(AlertStyle.color(lv));
            g.fill(new RoundRectangle2D.Float(w - cw - 10, 4, cw, 18, 12, 12));
            g.setColor(AlertStyle.onColor(lv));
            g.drawString(chip, w - cw - 2, 17);

            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            g.drawString(alert.category().label, 20, 16);
            g.setColor(new Color(255, 255, 255, 205));
            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            g.drawString(UiKit.ellipsize(alert.detail(), g.getFontMetrics(), w - 32), 20, 31);
            g.dispose();
        }
    }
}