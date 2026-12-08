package agosalert.client;

import agosalert.model.Location;

import javax.imageio.ImageIO;
import java.awt.Desktop;
import java.awt.image.BufferedImage;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.Locale;

/**
 * Google Maps access.
 *
 * - Static map image: needs a key with "Maps Static API" enabled. Provide it with the
 *   environment variable GOOGLE_MAPS_API_KEY (or -Dgoogle.maps.key=...). NEVER hard-code it in git.
 * - "Open in Google Maps": no key needed.
 */
public class MapsApiClient {

    public static String apiKey() {
        String key = System.getenv("GOOGLE_MAPS_API_KEY");
        if (key == null || key.isBlank()) key = System.getProperty("google.maps.key");
        return key == null ? "" : key.trim();
    }

    public static boolean hasApiKey() { return !apiKey().isEmpty(); }

    public static String staticMapUrl(Location loc, int zoom) {
        String center = String.format(Locale.US, "%.6f,%.6f", loc.getLatitude(), loc.getLongitude());
        return "https://maps.googleapis.com/maps/api/staticmap?center=" + center
                + "&zoom=" + zoom + "&size=640x640&scale=2&maptype=roadmap&language=en"
                + "&key=" + apiKey();
    }

    /** Returns the Google map image centred on the location, or null if no key / request failed. */
    public static BufferedImage fetchStaticMap(Location loc, int zoom) {
        if (!hasApiKey()) return null;
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) URI.create(staticMapUrl(loc, zoom)).toURL().openConnection();
            c.setConnectTimeout(5000);
            c.setReadTimeout(8000);
            c.setRequestProperty("User-Agent", "AgosAlert/1.0");
            if (c.getResponseCode() != 200) {
                System.err.println("Google Static Maps HTTP " + c.getResponseCode()
                        + " (is 'Maps Static API' enabled + billing on?)");
                return null;
            }
            try (var in = c.getInputStream()) { return ImageIO.read(in); }
        } catch (Exception e) {
            System.err.println("Google map failed: " + e.getMessage());
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    public static String googleMapsLink(Location loc) {
        return String.format(Locale.US, "https://www.google.com/maps/search/?api=1&query=%.6f,%.6f",
                loc.getLatitude(), loc.getLongitude());
    }

    public static void openInBrowser(Location loc) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(googleMapsLink(loc)));
            }
        } catch (Exception e) {
            System.err.println("Could not open browser: " + e.getMessage());
        }
    }
}
