package agosalert.model;

/** One advisory line (rainfall, thunderstorm, wind, heat, UV) with a severity level. */
public record WeatherAlert(Category category, Level level, String headline, String detail) {

    public enum Category {
        RAINFALL("Rainfall"), THUNDERSTORM("Thunderstorm"), WIND("Wind"), HEAT("Heat Index"), UV("UV Index");

        public final String label;
        Category(String label) { this.label = label; }
    }

    /** Ordered from calm to severe, so compareTo / ordinal can be used to find the worst one. */
    public enum Level {
        NORMAL("Normal"), YELLOW("Yellow Advisory"), ORANGE("Orange Warning"), RED("Red Alert");

        public final String label;
        Level(String label) { this.label = label; }

        public static Level max(Level a, Level b) { return a.ordinal() >= b.ordinal() ? a : b; }
    }
}
