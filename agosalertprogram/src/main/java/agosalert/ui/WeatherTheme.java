package agosalert.ui;

import java.awt.Color;

/** Gradient palettes (top -> middle -> bottom) that fade according to the weather. */
public enum WeatherTheme {
    CLEAR_DAY(new Color(2, 132, 199), new Color(56, 189, 248), new Color(125, 211, 252)),
    PARTLY_DAY(new Color(37, 99, 235), new Color(96, 165, 250), new Color(147, 197, 253)),
    CLOUDY(new Color(51, 65, 85), new Color(100, 116, 139), new Color(148, 163, 184)),
    FOG(new Color(71, 85, 105), new Color(120, 135, 155), new Color(165, 180, 198)),
    RAIN(new Color(30, 58, 138), new Color(37, 99, 235), new Color(96, 165, 250)),
    STORM(new Color(30, 27, 75), new Color(76, 29, 149), new Color(99, 102, 241)),
    CLEAR_NIGHT(new Color(15, 23, 42), new Color(30, 58, 138), new Color(99, 102, 241)),
    CLOUDY_NIGHT(new Color(15, 23, 42), new Color(51, 65, 85), new Color(100, 116, 139)),
    NEUTRAL(new Color(2, 132, 199), new Color(56, 189, 248), new Color(125, 211, 252));

    public final Color top, mid, bottom;

    WeatherTheme(Color top, Color mid, Color bottom) {
        this.top = top;
        this.mid = mid;
        this.bottom = bottom;
    }

    public static WeatherTheme of(int code, boolean day) {
        if (code < 0) return NEUTRAL;
        if (code >= 95) return STORM;
        if ((code >= 51 && code <= 67) || (code >= 80 && code <= 82)) return RAIN;
        if (code == 45 || code == 48) return FOG;
        if (code == 3) return day ? CLOUDY : CLOUDY_NIGHT;
        if (code == 2) return day ? PARTLY_DAY : CLOUDY_NIGHT;
        return day ? CLEAR_DAY : CLEAR_NIGHT;
    }
}
