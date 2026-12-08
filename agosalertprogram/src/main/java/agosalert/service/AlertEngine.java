package agosalert.service;

import agosalert.model.WeatherAlert;
import agosalert.model.WeatherAlert.Category;
import agosalert.model.WeatherAlert.Level;
import agosalert.model.WeatherData;

import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns raw Open-Meteo numbers into simple advisory levels (Normal / Yellow / Orange / Red).
 *
 * NOTE: these are AgosAlert's own advisories derived from forecast data. They are NOT official
 * PAGASA warnings. The rainfall-rate and heat-index bands follow PAGASA's published colour/category
 * scheme; the daily-total, wind and UV cut-offs are our own rules of thumb.
 */
public final class AlertEngine {

    private static final Pattern NUMBER = Pattern.compile("^\\s*(\\d+(?:\\.\\d+)?)");

    private AlertEngine() {}

    /** Current advisories: one row per category (always 5 rows when there is data, empty when offline). */
    public static List<WeatherAlert> evaluate(WeatherData d) {
        List<WeatherAlert> out = new ArrayList<>();
        if (d == null || d.getStatus() == WeatherData.Status.OFFLINE) return out;
        out.add(rainfall(d));
        out.add(thunder(d));
        out.add(wind(d));
        out.add(heat(d));
        out.add(uv(d));
        return out;
    }

    public static Level highest(List<WeatherAlert> alerts) {
        Level top = Level.NORMAL;
        for (WeatherAlert a : alerts) top = Level.max(top, a.level());
        return top;
    }

    // ---------------------------------------------------------------- categories

    private static WeatherAlert rainfall(WeatherData d) {
        double mm = d.getRainMm();                       // mm in the latest hour (~ mm/h)
        int code = d.getWeatherCode();
        Level lv = Level.NORMAL;
        String why = "No significant rain right now.";

        if (mm >= 30) { lv = Level.RED;    why = String.format(Locale.US, "Intense rainfall (%.1f mm/h). Serious flooding is possible.", mm); }
        else if (mm >= 15) { lv = Level.ORANGE; why = String.format(Locale.US, "Heavy rainfall (%.1f mm/h). Flooding is threatening.", mm); }
        else if (mm >= 7.5) { lv = Level.YELLOW; why = String.format(Locale.US, "Moderate to heavy rainfall (%.1f mm/h). Watch for flooding.", mm); }
        else if (code == 65 || code == 67 || code == 82) { lv = Level.YELLOW; why = "Heavy rain reported. Watch low-lying areas."; }
        else if (mm > 0.1) { why = String.format(Locale.US, "Light rain (%.1f mm/h).", mm); }

        if (!d.getWeek().isEmpty()) {
            double day = d.getWeek().get(0).rainMm();
            Level dl = day >= 100 ? Level.RED : day >= 50 ? Level.ORANGE : day >= 25 ? Level.YELLOW : Level.NORMAL;
            if (dl.ordinal() > lv.ordinal()) {
                lv = dl;
                why = String.format(Locale.US, "About %.0f mm of rain expected today.", day);
            }
        }
        return new WeatherAlert(Category.RAINFALL, lv, headline(lv, "Rainfall"), why);
    }

    private static WeatherAlert thunder(WeatherData d) {
        int code = d.getWeatherCode();
        Level lv = Level.NORMAL;
        String why = "No thunderstorm activity detected.";
        if (code == 96 || code == 99) { lv = Level.RED; why = "Severe thunderstorm with possible hail. Stay indoors."; }
        else if (code >= 95) { lv = Level.ORANGE; why = "Thunderstorm in progress. Avoid open areas."; }
        else {
            for (WeatherData.Hour h : d.getHourly()) {
                if (h.weatherCode() >= 95) { lv = Level.YELLOW; why = "Thunderstorms possible within the next 6 hours."; break; }
            }
        }
        return new WeatherAlert(Category.THUNDERSTORM, lv, headline(lv, "Thunderstorm"), why);
    }

    private static WeatherAlert wind(WeatherData d) {
        double kmh = parseLeadingNumber(d.getWindSpeed());
        Level lv = Level.NORMAL;
        String why = Double.isNaN(kmh) ? "No wind data." : String.format(Locale.US, "Wind at %.0f km/h. Calm to breezy.", kmh);
        if (!Double.isNaN(kmh)) {
            if (kmh >= 89) { lv = Level.RED; why = String.format(Locale.US, "Destructive winds (%.0f km/h).", kmh); }
            else if (kmh >= 62) { lv = Level.ORANGE; why = String.format(Locale.US, "Damaging winds (%.0f km/h). Secure loose objects.", kmh); }
            else if (kmh >= 40) { lv = Level.YELLOW; why = String.format(Locale.US, "Strong winds (%.0f km/h).", kmh); }
        }
        return new WeatherAlert(Category.WIND, lv, headline(lv, "Wind"), why);
    }

    private static WeatherAlert heat(WeatherData d) {
        double hi = heatIndexC(d.getTemperature(), d.getHumidity());
        Level lv = Level.NORMAL;
        String why = String.format(Locale.US, "Heat index %.0f°C. No heat risk.", hi);
        if (hi >= 52) { lv = Level.RED; why = String.format(Locale.US, "Heat index %.0f°C: extreme danger. Heat stroke is imminent.", hi); }
        else if (hi >= 42) { lv = Level.RED; why = String.format(Locale.US, "Heat index %.0f°C: danger. Heat cramps and exhaustion likely.", hi); }
        else if (hi >= 39) { lv = Level.ORANGE; why = String.format(Locale.US, "Heat index %.0f°C. Limit time outdoors.", hi); }
        else if (hi >= 33) { lv = Level.YELLOW; why = String.format(Locale.US, "Heat index %.0f°C: extreme caution. Drink water often.", hi); }
        return new WeatherAlert(Category.HEAT, lv, headline(lv, "Heat"), why);
    }

    private static WeatherAlert uv(WeatherData d) {
        double uv = d.getWeek().isEmpty() ? 0 : d.getWeek().get(0).uvMax();
        Level lv = Level.NORMAL;
        String why = String.format(Locale.US, "Peak UV index today: %.0f.", uv);
        if (uv >= 11) { lv = Level.ORANGE; why = String.format(Locale.US, "Extreme UV (peak %.0f). Avoid midday sun.", uv); }
        else if (uv >= 8) { lv = Level.YELLOW; why = String.format(Locale.US, "Very high UV (peak %.0f). Use sunscreen and a hat.", uv); }
        return new WeatherAlert(Category.UV, lv, headline(lv, "UV"), why);
    }

    private static String headline(Level lv, String what) {
        return lv == Level.NORMAL ? what + ": Normal" : what + ": " + lv.label;
    }

    // ---------------------------------------------------------------- weekly outlook

    /** Severity of one forecast day (used to colour the weekly calendar). */
    public static Level dayLevel(WeatherData.WeekDay w) {
        Level lv = Level.NORMAL;
        if (w.rainMm() >= 100) lv = Level.RED;
        else if (w.rainMm() >= 50) lv = Level.ORANGE;
        else if (w.rainMm() >= 25) lv = Level.YELLOW;
        if (w.weatherCode() == 96 || w.weatherCode() == 99) lv = Level.max(lv, Level.RED);
        else if (w.weatherCode() >= 95) lv = Level.max(lv, Level.ORANGE);
        if (w.windMax() >= 89) lv = Level.max(lv, Level.RED);
        else if (w.windMax() >= 62) lv = Level.max(lv, Level.ORANGE);
        else if (w.windMax() >= 40) lv = Level.max(lv, Level.YELLOW);
        if (w.uvMax() >= 11) lv = Level.max(lv, Level.ORANGE);
        else if (w.uvMax() >= 8) lv = Level.max(lv, Level.YELLOW);
        return lv;
    }

    /** Plain-language report for one forecast day. */
    public static String dayReport(WeatherData.WeekDay w, String condition) {
        StringBuilder sb = new StringBuilder();
        String dow = w.date().getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.US);
        sb.append(dow).append(": ").append(condition.toLowerCase(Locale.US)).append(", between ")
          .append(Math.round(w.tempMin())).append("° and ").append(Math.round(w.tempMax())).append("°C. ");

        if (w.rainChance() >= 70)      sb.append("Rain is very likely (").append(w.rainChance()).append("%)");
        else if (w.rainChance() >= 40) sb.append("Showers are possible (").append(w.rainChance()).append("%)");
        else                           sb.append("Mostly dry (").append(w.rainChance()).append("% chance of rain)");
        if (w.rainMm() >= 1) sb.append(String.format(Locale.US, " with about %.0f mm expected", w.rainMm()));
        sb.append(". ");

        int peak = -1, best = 0;
        for (int h = 0; h < w.hourlyRain().length; h++) {
            if (w.hourlyRain()[h] > best) { best = w.hourlyRain()[h]; peak = h; }
        }
        if (peak >= 0 && best >= 40) sb.append("Rain is most likely around ").append(hourLabel(peak)).append(". ");

        if (w.windMax() >= 40) sb.append(String.format(Locale.US, "Gusty winds up to %.0f km/h. ", w.windMax()));

        Level lv = dayLevel(w);
        boolean wet = w.rainMm() >= 25 || w.weatherCode() >= 95;
        boolean windy = w.windMax() >= 40;
        boolean uvHigh = w.uvMax() >= 8;
        if (lv == Level.NORMAL) {
            sb.append("No weather advisories for this day.");
        } else if (wet) {
            switch (lv) {
                case RED -> sb.append("Red alert: avoid unnecessary travel and stay away from flood-prone areas.");
                case ORANGE -> sb.append("Orange warning: prepare for disruptions and avoid flood-prone roads.");
                default -> sb.append("Yellow advisory: carry an umbrella and watch low-lying areas for flooding.");
            }
        } else if (windy) {
            sb.append("Strong winds expected: secure loose objects and take care when travelling.");
        } else if (uvHigh) {
            sb.append("Very high UV: use sunscreen, wear a hat and avoid the midday sun.");
        } else {
            sb.append(lv.label).append(": stay updated.");
        }
        return sb.toString().trim();
    }

    public static String hourLabel(int hour24) {
        int h = hour24 % 12 == 0 ? 12 : hour24 % 12;
        return h + (hour24 < 12 ? " AM" : " PM");
    }

    // ---------------------------------------------------------------- math

    /** Heat index in °C (Rothfusz regression; only meaningful from ~27°C up). */
    public static double heatIndexC(double tC, double rh) {
        if (tC < 27) return tC;
        double t = tC * 9 / 5 + 32;
        double hi = -42.379 + 2.04901523 * t + 10.14333127 * rh - 0.22475541 * t * rh
                - 0.00683783 * t * t - 0.05481717 * rh * rh + 0.00122874 * t * t * rh
                + 0.00085282 * t * rh * rh - 0.00000199 * t * t * rh * rh;
        return Math.max(tC, (hi - 32) * 5 / 9);
    }

    private static double parseLeadingNumber(String s) {
        if (s == null) return Double.NaN;
        Matcher m = NUMBER.matcher(s);
        return m.find() ? Double.parseDouble(m.group(1)) : Double.NaN;
    }
}
