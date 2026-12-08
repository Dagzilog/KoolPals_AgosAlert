package agosalert.service;

import agosalert.model.WeatherData;
import agosalert.repository.WeatherRepository;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Business logic around weather: caches results, and if the network drops it keeps
 * showing the last good reading (flagged CACHED) instead of fake numbers.
 */
public class WeatherService {
    private static final Duration CACHE_TTL = Duration.ofMinutes(5);

    private final WeatherRepository weatherRepository;
    private WeatherData lastGood;
    private long lastFetchNanos;

    public WeatherService(WeatherRepository weatherRepository) {
        this.weatherRepository = weatherRepository;
    }

    public WeatherData getWeatherData() { return getWeatherData(false); }

    /** @param force true = skip the cache (used by the refresh button). Safe to call off the EDT. */
    public synchronized WeatherData getWeatherData(boolean force) {
        boolean fresh = lastGood != null
                && (System.nanoTime() - lastFetchNanos) < CACHE_TTL.toNanos();
        if (fresh && !force) return lastGood;

        try {
            WeatherData data = weatherRepository.fetchWeather();
            lastGood = data;
            lastFetchNanos = System.nanoTime();
            return data;
        } catch (IOException e) {
            System.err.println("Weather fetch failed: " + e.getMessage());
            if (lastGood != null) {
                return lastGood.withStatus(WeatherData.Status.CACHED);
            }
            return offline();
        }
    }

    private WeatherData offline() {
        return new WeatherData(weatherRepository.getLocation().getDisplayName(), 0, "No connection", 0, "-- km/h")
                .details(0, -1, true, 0, 0, 0, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")))
                .withStatus(WeatherData.Status.OFFLINE);
    }
}
