package agosalert.repository;

import agosalert.model.Location;
import agosalert.model.WeatherData;
import agosalert.util.MiniJson;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pulls live weather for ONE exact point (Brgy. Hulong Duhat, Malabon) from Open-Meteo
 * (free, no API key): current conditions + next hours + 5-day outlook.
 */
public class WeatherRepository {

    private static final String[] COMPASS = {"N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE",
            "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW"};

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(6))
            .build();

    private final Location location;

    public WeatherRepository() { this(Location.HULONG_DUHAT); }

    public WeatherRepository(Location location) { this.location = location; }

    public Location getLocation() { return location; }

    String buildUrl() {
        return "https://api.open-meteo.com/v1/forecast"
                + "?latitude=" + location.getLatitude()
                + "&longitude=" + location.getLongitude()
                + "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,"
                + "precipitation,weather_code,pressure_msl,wind_speed_10m,wind_direction_10m"
                + "&hourly=temperature_2m,precipitation_probability,weather_code"
                + "&daily=weather_code,temperature_2m_max,temperature_2m_min,"
                + "precipitation_probability_max,precipitation_sum,"
                + "wind_speed_10m_max,uv_index_max,sunrise,sunset"
                + "&wind_speed_unit=kmh&forecast_days=7&timezone=Asia%2FManila";
    }

    /** Fetches and parses weather. Retries twice; throws IOException if all attempts fail. */
    public WeatherData fetchWeather() throws IOException {
        IOException last = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(buildUrl()))
                        .timeout(Duration.ofSeconds(8))
                        .header("User-Agent", "AgosAlert/1.0")
                        .GET().build();
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 200) {
                    throw new IOException("Weather API returned HTTP " + response.statusCode());
                }
                return parse(response.body());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Interrupted", e);
            } catch (IOException | RuntimeException e) {
                last = (e instanceof IOException io) ? io : new IOException("Bad weather response: " + e.getMessage(), e);
                try { Thread.sleep(400L * attempt); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); break; }
            }
        }
        throw last != null ? last : new IOException("Weather request failed");
    }

    WeatherData parse(String body) {
        Map<String, Object> root = MiniJson.asObject(MiniJson.parse(body));
        Map<String, Object> cur = MiniJson.asObject(root.get("current"));
        if (cur.isEmpty()) throw new IllegalArgumentException("Missing 'current' block");

        double temp = MiniJson.number(cur.get("temperature_2m"), Double.NaN);
        if (Double.isNaN(temp)) throw new IllegalArgumentException("Missing temperature");

        double feels = MiniJson.number(cur.get("apparent_temperature"), temp);
        int humidity = (int) Math.round(MiniJson.number(cur.get("relative_humidity_2m"), 0));
        int code = (int) MiniJson.number(cur.get("weather_code"), -1);
        boolean isDay = MiniJson.number(cur.get("is_day"), 1) >= 1;
        double rainNow = MiniJson.number(cur.get("precipitation"), 0);
        double pressure = MiniJson.number(cur.get("pressure_msl"), 0);
        double wind = MiniJson.number(cur.get("wind_speed_10m"), 0);
        double dir = MiniJson.number(cur.get("wind_direction_10m"), 0);
        String time = MiniJson.string(cur.get("time"), "");

        String windText = String.format(Locale.US, "%.1f km/h %s", wind, COMPASS[(int) Math.round(dir / 22.5) % 16]);

        // ---- hourly: start at the current hour, take 6 ----
        Map<String, Object> h = MiniJson.asObject(root.get("hourly"));
        List<Object> hTime = MiniJson.asList(h.get("time"));
        List<Object> hTemp = MiniJson.asList(h.get("temperature_2m"));
        List<Object> hRain = MiniJson.asList(h.get("precipitation_probability"));
        List<Object> hCode = MiniJson.asList(h.get("weather_code"));

        int start = 0;
        String curHour = time.length() >= 13 ? time.substring(0, 13) : "";
        for (int i = 0; i < hTime.size(); i++) {
            if (String.valueOf(hTime.get(i)).startsWith(curHour)) { start = i; break; }
        }

        List<WeatherData.Hour> hours = new ArrayList<>();
        DateTimeFormatter hf = DateTimeFormatter.ofPattern("h a", Locale.US);
        for (int i = start; i < Math.min(start + 6, hTime.size()); i++) {
            LocalDateTime t = LocalDateTime.parse(String.valueOf(hTime.get(i)));
            int hr = t.getHour();
            hours.add(new WeatherData.Hour(
                    i == start ? "Now" : t.format(hf),
                    (int) MiniJson.number(MiniJson.at(hCode, i), 0),
                    hr >= 6 && hr < 18,
                    MiniJson.number(MiniJson.at(hTemp, i), temp),
                    (int) Math.round(MiniJson.number(MiniJson.at(hRain, i), 0))));
        }

        int rainChanceNow = hours.isEmpty() ? 0 : hours.get(0).rainChance();

        // ---- daily ----
        Map<String, Object> d = MiniJson.asObject(root.get("daily"));
        List<Object> dTime = MiniJson.asList(d.get("time"));
        List<Object> dCode = MiniJson.asList(d.get("weather_code"));
        List<Object> dMax = MiniJson.asList(d.get("temperature_2m_max"));
        List<Object> dMin = MiniJson.asList(d.get("temperature_2m_min"));
        List<Object> dRain = MiniJson.asList(d.get("precipitation_probability_max"));
        List<Object> dSum = MiniJson.asList(d.get("precipitation_sum"));

        List<WeatherData.Day> days = new ArrayList<>();
        for (int i = 0; i < Math.min(5, dTime.size()); i++) {
            LocalDate date = LocalDate.parse(String.valueOf(dTime.get(i)));
            days.add(new WeatherData.Day(
                    i == 0 ? "Today" : date.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.US),
                    (int) MiniJson.number(MiniJson.at(dCode, i), 0),
                    MiniJson.number(MiniJson.at(dMax, i), temp),
                    MiniJson.number(MiniJson.at(dMin, i), temp),
                    (int) Math.round(MiniJson.number(MiniJson.at(dRain, i), 0)),
                    MiniJson.number(MiniJson.at(dSum, i), 0)));
        }

        // ---- 7-day week (Weather page): per-day stats + 24 hourly points for the detail chart ----
        List<Object> dWind = MiniJson.asList(d.get("wind_speed_10m_max"));
        List<Object> dUv = MiniJson.asList(d.get("uv_index_max"));
        List<Object> dRise = MiniJson.asList(d.get("sunrise"));
        List<Object> dSet = MiniJson.asList(d.get("sunset"));
        List<WeatherData.WeekDay> week = new ArrayList<>();
        for (int i = 0; i < Math.min(7, dTime.size()); i++) {
            double[] ht = new double[24];
            int[] hr = new int[24];
            for (int k = 0; k < 24; k++) {
                int idx = i * 24 + k;
                ht[k] = MiniJson.number(MiniJson.at(hTemp, idx), Double.NaN);
                hr[k] = (int) Math.round(MiniJson.number(MiniJson.at(hRain, idx), 0));
            }
            week.add(new WeatherData.WeekDay(
                    LocalDate.parse(String.valueOf(dTime.get(i))),
                    (int) MiniJson.number(MiniJson.at(dCode, i), 0),
                    MiniJson.number(MiniJson.at(dMax, i), temp),
                    MiniJson.number(MiniJson.at(dMin, i), temp),
                    (int) Math.round(MiniJson.number(MiniJson.at(dRain, i), 0)),
                    MiniJson.number(MiniJson.at(dSum, i), 0),
                    MiniJson.number(MiniJson.at(dWind, i), 0),
                    MiniJson.number(MiniJson.at(dUv, i), 0),
                    clock(MiniJson.string(MiniJson.at(dRise, i), "")),
                    clock(MiniJson.string(MiniJson.at(dSet, i), "")),
                    ht, hr));
        }

        String updated = time.length() >= 16 ? time.substring(11, 16) : "--";

        return new WeatherData(location.getDisplayName(), temp, describe(code), humidity, windText)
                .details(feels, code, isDay, rainChanceNow, rainNow, pressure, updated)
                .forecasts(hours, days)
                .withWeek(week)
                .withStatus(WeatherData.Status.LIVE);
    }

    /** "2026-12-08T06:12" -> "6:12 AM" (or "--" if missing). */
    private static String clock(String iso) {
        try {
            return LocalDateTime.parse(iso).format(DateTimeFormatter.ofPattern("h:mm a", Locale.US));
        } catch (RuntimeException e) {
            return "--";
        }
    }

    /** WMO weather interpretation codes -> readable text. */
    public static String describe(int code) {
        return switch (code) {
            case 0 -> "Clear Sky";
            case 1 -> "Mostly Clear";
            case 2 -> "Partly Cloudy";
            case 3 -> "Overcast";
            case 45, 48 -> "Foggy";
            case 51, 53, 55, 56, 57 -> "Light Drizzle";
            case 61, 63 -> "Rain";
            case 65, 66, 67 -> "Heavy Rain";
            case 71, 73, 75, 77, 85, 86 -> "Snow";
            case 80, 81 -> "Rain Showers";
            case 82 -> "Violent Showers";
            case 95 -> "Thunderstorm";
            case 96, 99 -> "Severe Thunderstorm";
            default -> "Unknown";
        };
    }
}
