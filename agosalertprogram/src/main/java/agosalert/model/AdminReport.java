package agosalert.model;

import agosalert.model.WeatherAlert.Level;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * A weather report written by an admin. It is shown to users on the Weather page
 * on {@link #date()} (all day, or only between {@link #start()} and {@link #end()}).
 * {@code id} is 0 before the report is inserted into SQLite.
 */
public record AdminReport(
        int id,
        LocalDate date,
        boolean allDay,
        LocalTime start,
        LocalTime end,
        Level level,
        String title,
        String message,
        String author
) {
    public boolean isActiveAt(LocalDate d, LocalTime t) {
        if (!date.equals(d)) return false;
        if (allDay) return true;
        if (start == null || end == null || t == null) return true;
        return !t.isBefore(start) && t.isBefore(end);
    }

    public String timeLabel() {
        if (allDay || start == null || end == null) return "All day";
        return fmt(start) + " – " + fmt(end);
    }

    private static String fmt(LocalTime t) {
        int h = t.getHour() % 12 == 0 ? 12 : t.getHour() % 12;
        return String.format("%d:%02d %s", h, t.getMinute(), t.getHour() < 12 ? "AM" : "PM");
    }
}