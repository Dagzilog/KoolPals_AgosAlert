package agosalert.ui;

import agosalert.model.Location;
import agosalert.model.WeatherData;
import agosalert.service.WeatherService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The whole dashboard page (weather gradient card + Google map). Frame-free so it can be reused/tested. */
public class DashboardPanel extends JPanel {

    private static final Color PAGE_BG = new Color(224, 242, 254);

    private final WeatherService weatherService;

    private GradientPanel weatherPanel;
    private MapPanel mapPanel;

    private JLabel regionValLabel, tempValLabel, conditionValLabel, feelsLabel, updatedLabel;
    private GlassCard humidityCard, windCard, rainCard, rainfallCard;
    private HeroIcon heroIcon;
    private ForecastStrip hourlyStrip, dailyStrip;
    private JButton refreshButton;
    private SwingWorker<WeatherData, Void> loader;
    private javax.swing.Timer autoRefresh;

    public DashboardPanel(WeatherService weatherService) {
        super(new GridBagLayout());
        this.weatherService = weatherService;
        setBackground(PAGE_BG);
        setBorder(new EmptyBorder(18, 18, 18, 18));

        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.BOTH;
        gc.weighty = 1;
        gc.insets = new Insets(0, 0, 0, 9);
        gc.gridx = 0; gc.weightx = 0.56;
        add(buildWeatherPanel(), gc);

        gc.insets = new Insets(0, 9, 0, 0);
        gc.gridx = 1; gc.weightx = 0.44;
        mapPanel = new MapPanel(Location.HULONG_DUHAT);
        add(mapPanel, gc);

        loadWeather(false);
        // keep the dashboard live: auto-refresh every 10 minutes
        autoRefresh = new javax.swing.Timer(10 * 60 * 1000, e -> loadWeather(true));
        autoRefresh.start();
    }

    @Override
    public void removeNotify() {
        if (autoRefresh != null) autoRefresh.stop();   // window closed / logged out
        super.removeNotify();
    }

    private JComponent buildWeatherPanel() {
        weatherPanel = new GradientPanel();
        weatherPanel.setLayout(new BoxLayout(weatherPanel, BoxLayout.Y_AXIS));
        weatherPanel.setBorder(new EmptyBorder(20, 22, 20, 22));

        // header row: title + updated status
        JLabel title = new JLabel("Today's Forecast");
        title.setFont(new Font("SansSerif", Font.BOLD, 19));
        title.setForeground(Color.WHITE);
        updatedLabel = new JLabel("Loading...");
        updatedLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        updatedLabel.setForeground(new Color(255, 255, 255, 200));
        JPanel header = row();
        header.add(title, BorderLayout.WEST);
        header.add(updatedLabel, BorderLayout.EAST);
        weatherPanel.add(header);

        regionValLabel = new JLabel(Location.HULONG_DUHAT.getDisplayName());
        regionValLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        regionValLabel.setForeground(new Color(255, 255, 255, 220));
        regionValLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        weatherPanel.add(Box.createVerticalStrut(2));
        weatherPanel.add(left(regionValLabel));
        weatherPanel.add(Box.createVerticalStrut(8));

        // hero: icon + big temperature + condition
        heroIcon = new HeroIcon();
        tempValLabel = new JLabel("--°");
        tempValLabel.setFont(new Font("SansSerif", Font.BOLD, 66));
        tempValLabel.setForeground(Color.WHITE);
        conditionValLabel = new JLabel("Loading...");
        conditionValLabel.setFont(new Font("SansSerif", Font.BOLD, 19));
        conditionValLabel.setForeground(Color.WHITE);
        feelsLabel = new JLabel(" ");
        feelsLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        feelsLabel.setForeground(new Color(255, 255, 255, 210));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(left(tempValLabel));
        text.add(left(conditionValLabel));
        text.add(left(feelsLabel));

        JPanel hero = new JPanel(new BorderLayout(14, 0));
        hero.setOpaque(false);
        hero.add(heroIcon, BorderLayout.WEST);
        hero.add(text, BorderLayout.CENTER);
        hero.setAlignmentX(Component.LEFT_ALIGNMENT);
        hero.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
        weatherPanel.add(hero);
        weatherPanel.add(Box.createVerticalStrut(10));

        // stat cards (same labels + accent bars as the original design)
        humidityCard = new GlassCard("Humidity", new Color(14, 165, 233));
        windCard = new GlassCard("Wind Speed", new Color(148, 163, 184));
        rainCard = new GlassCard("Chance of Rain", new Color(96, 165, 250));
        rainfallCard = new GlassCard("Rainfall Now", new Color(45, 212, 191));
        JPanel grid = new JPanel(new GridLayout(2, 2, 10, 10));
        grid.setOpaque(false);
        grid.add(humidityCard);
        grid.add(windCard);
        grid.add(rainCard);
        grid.add(rainfallCard);
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 124));
        weatherPanel.add(grid);

        weatherPanel.add(Box.createVerticalStrut(12));
        weatherPanel.add(sectionLabel("NEXT HOURS"));
        hourlyStrip = new ForecastStrip();
        hourlyStrip.setAlignmentX(Component.LEFT_ALIGNMENT);
        weatherPanel.add(hourlyStrip);

        weatherPanel.add(Box.createVerticalStrut(10));
        weatherPanel.add(sectionLabel("5-DAY OUTLOOK"));
        dailyStrip = new ForecastStrip();
        dailyStrip.setAlignmentX(Component.LEFT_ALIGNMENT);
        weatherPanel.add(dailyStrip);

        weatherPanel.add(Box.createVerticalGlue());
        weatherPanel.add(Box.createVerticalStrut(12));

        refreshButton = new GlassButton("Fetch Latest Live Weather & Map");
        refreshButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        refreshButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        refreshButton.addActionListener(e -> {
            loadWeather(true);
            mapPanel.reloadMap();
        });
        weatherPanel.add(refreshButton);
        return weatherPanel;
    }

    // ---------- data loading (off the UI thread, so the window never freezes) ----------
    private void loadWeather(boolean force) {
        if (loader != null && !loader.isDone()) return;
        refreshButton.setEnabled(false);
        refreshButton.setText("Fetching...");
        updatedLabel.setText("Updating...");

        loader = new SwingWorker<>() {
            @Override
            protected WeatherData doInBackground() {
                return weatherService.getWeatherData(force);
            }

            @Override
            protected void done() {
                try {
                    render(get());
                } catch (Exception e) {
                    updatedLabel.setText("Update failed");
                } finally {
                    refreshButton.setEnabled(true);
                    refreshButton.setText("Fetch Latest Live Weather & Map");
                }
            }
        };
        loader.execute();
    }

    void render(WeatherData d) {
        boolean offline = d.getStatus() == WeatherData.Status.OFFLINE;

        regionValLabel.setText(d.getLocation());
        tempValLabel.setText(offline ? "--°" : Math.round(d.getTemperature()) + "°");
        conditionValLabel.setText(d.getCondition());
        feelsLabel.setText(offline ? "Check your internet connection"
                : String.format(Locale.US, "Feels like %d°C", Math.round(d.getFeelsLike())));

        humidityCard.setValue(offline ? "--" : d.getHumidity() + "%");
        windCard.setValue(d.getWindSpeed());
        rainCard.setValue(offline ? "--" : d.getRainChance() + "%");
        rainfallCard.setValue(offline ? "--" : String.format(Locale.US, "%.1f mm", d.getRainMm()));

        switch (d.getStatus()) {
            case LIVE -> updatedLabel.setText("● Live  •  Updated " + d.getUpdatedAt());
            case CACHED -> updatedLabel.setText("○ Offline  •  Last data " + d.getUpdatedAt());
            default -> updatedLabel.setText("○ Offline");
        }

        heroIcon.set(d.getWeatherCode(), d.isDay());
        weatherPanel.setTheme(WeatherTheme.of(d.getWeatherCode(), d.isDay()));
        AppState.publish(d);   // flyout, map card and the other pages follow the same gradient

        List<ForecastStrip.Cell> hours = new ArrayList<>();
        for (WeatherData.Hour h : d.getHourly()) {
            hours.add(new ForecastStrip.Cell(h.label(), h.weatherCode(), h.day(),
                    Math.round(h.temp()) + "°", h.rainChance() + "% rain"));
        }
        hourlyStrip.setCells(hours);

        List<ForecastStrip.Cell> days = new ArrayList<>();
        for (WeatherData.Day day : d.getDaily()) {
            days.add(new ForecastStrip.Cell(day.label(), day.weatherCode(), true,
                    Math.round(day.tempMax()) + "° / " + Math.round(day.tempMin()) + "°",
                    day.rainChance() + "% rain"));
        }
        dailyStrip.setCells(days);
    }

    // ---------- small layout helpers ----------
    private static JPanel row() {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        return p;
    }

    private static JComponent left(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private static JLabel sectionLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", Font.BOLD, 11));
        l.setForeground(new Color(255, 255, 255, 200));
        l.setBorder(new EmptyBorder(0, 4, 5, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    /** Big weather icon beside the temperature. */
    private static class HeroIcon extends JComponent {
        private int code = -1;
        private boolean day = true;

        HeroIcon() { setPreferredSize(new Dimension(112, 112)); }

        void set(int code, boolean day) {
            this.code = code;
            this.day = day;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            WeatherIcon.paint((Graphics2D) g, code, day, 0, 0, 112);
        }
    }
}
