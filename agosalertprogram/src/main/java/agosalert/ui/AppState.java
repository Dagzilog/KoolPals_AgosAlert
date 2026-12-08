package agosalert.ui;

import agosalert.model.WeatherAlert;
import agosalert.model.WeatherData;
import agosalert.service.AlertEngine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Tiny shared state so every page (flyout, dashboard, weather, map) wears the SAME weather gradient.
 * The dashboard publishes each fresh reading here; everything else just listens. EDT only.
 */
public final class AppState {

    public interface Listener {
        void onWeather(WeatherData data, WeatherTheme theme, List<WeatherAlert> alerts);
    }

    private static final List<Listener> LISTENERS = new ArrayList<>();
    private static WeatherData latest;
    private static WeatherTheme theme = WeatherTheme.NEUTRAL;
    private static List<WeatherAlert> alerts = Collections.emptyList();

    private AppState() {}

    public static void publish(WeatherData d) {
        latest = d;
        theme = d.getStatus() == WeatherData.Status.OFFLINE ? WeatherTheme.NEUTRAL
                : WeatherTheme.of(d.getWeatherCode(), d.isDay());
        alerts = AlertEngine.evaluate(d);
        for (Listener l : new ArrayList<>(LISTENERS)) l.onWeather(latest, theme, alerts);
    }

    /** @param replay true = immediately call the listener with the current state (if any data exists). */
    public static void addListener(Listener l, boolean replay) {
        LISTENERS.add(l);
        if (replay) l.onWeather(latest, theme, alerts);
    }

    /** Drops every listener (used on logout so the old dashboard stops receiving updates). */
    public static void clearListeners() { LISTENERS.clear(); }

    public static WeatherData latest() { return latest; }
    public static WeatherTheme theme() { return theme; }
    public static List<WeatherAlert> alerts() { return alerts; }
    public static WeatherAlert.Level level() { return AlertEngine.highest(alerts); }
}
