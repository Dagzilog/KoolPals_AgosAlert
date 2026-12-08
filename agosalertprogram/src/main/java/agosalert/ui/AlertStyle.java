package agosalert.ui;

import agosalert.model.WeatherAlert.Level;

import java.awt.Color;

/** Colours for the four alert levels (shared by the flyout badge, alert cards and the calendar). */
public final class AlertStyle {
    private AlertStyle() {}

    public static Color color(Level l) {
        return switch (l) {
            case RED -> new Color(239, 68, 68);
            case ORANGE -> new Color(249, 115, 22);
            case YELLOW -> new Color(250, 204, 21);
            default -> new Color(52, 211, 153);
        };
    }

    /** Text colour that stays readable on top of {@link #color(Level)}. */
    public static Color onColor(Level l) {
        return l == Level.YELLOW ? new Color(66, 32, 6) : Color.WHITE;
    }
}
