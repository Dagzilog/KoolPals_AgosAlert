package agosalert.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// eto naman structure or data sets dapat ng weather app
public class WeatherData {

    public enum Status { LIVE, CACHED, OFFLINE }

    /** One hour in the "next hours" strip. */
    public record Hour(String label, int weatherCode, boolean day, double temp, int rainChance) {}

    /** One day in the multi-day outlook. */
    public record Day(String label, int weatherCode, double tempMax, double tempMin, int rainChance, double rainMm) {}

    /** One day of the 7-day outlook used by the Weather page (calendar + report). */
    public record WeekDay(LocalDate date, int weatherCode, double tempMax, double tempMin,
                          int rainChance, double rainMm, double windMax, double uvMax,
                          String sunrise, String sunset,
                          double[] hourlyTemp, int[] hourlyRain) {}

    private String location;
    private double temperature;
    private String condition;
    private int humidity;
    private String windSpeed;

    // extended fields (all have safe defaults so the old 5-arg constructor still works)
    private double feelsLike;
    private int weatherCode = -1;
    private boolean day = true;
    private int rainChance;
    private double rainMm;
    private double pressure;
    private String updatedAt = "--";
    private Status status = Status.LIVE;
    private List<Hour> hourly = new ArrayList<>();
    private List<Day> daily = new ArrayList<>();
    private List<WeekDay> week = new ArrayList<>();

    public WeatherData(String location, double temperature, String condition, int humidity, String windSpeed) {
        this.location = location;
        this.temperature = temperature;
        this.condition = condition;
        this.humidity = humidity;
        this.windSpeed = windSpeed;
        this.feelsLike = temperature;
    }

    public String getLocation() { return location; }
    public double getTemperature() { return temperature; }
    public String getCondition() { return condition; }
    public int getHumidity() { return humidity; }
    public String getWindSpeed() { return windSpeed; }

    public double getFeelsLike() { return feelsLike; }
    public int getWeatherCode() { return weatherCode; }
    public boolean isDay() { return day; }
    public int getRainChance() { return rainChance; }
    public double getRainMm() { return rainMm; }
    public double getPressure() { return pressure; }
    public String getUpdatedAt() { return updatedAt; }
    public Status getStatus() { return status; }
    public List<Hour> getHourly() { return hourly; }
    public List<Day> getDaily() { return daily; }
    public List<WeekDay> getWeek() { return week; }

    public WeatherData details(double feelsLike, int weatherCode, boolean day, int rainChance,
                               double rainMm, double pressure, String updatedAt) {
        this.feelsLike = feelsLike;
        this.weatherCode = weatherCode;
        this.day = day;
        this.rainChance = rainChance;
        this.rainMm = rainMm;
        this.pressure = pressure;
        this.updatedAt = updatedAt;
        return this;
    }

    public WeatherData forecasts(List<Hour> hourly, List<Day> daily) {
        this.hourly = hourly;
        this.daily = daily;
        return this;
    }

    public WeatherData withWeek(List<WeekDay> week) {
        this.week = week;
        return this;
    }

    public WeatherData withStatus(Status status) {
        this.status = status;
        return this;
    }
}
