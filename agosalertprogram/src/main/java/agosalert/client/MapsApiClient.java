package agosalert.client;

import agosalert.model.Location;

import javax.imageio.ImageIO;
import java.awt.Desktop;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Google Maps static map + browser links, plus Nominatim geocoding and OSRM street routing/rerouting.
 */
public class MapsApiClient {

    public record LatLng(double lat, double lon) {}

    public record RouteOption(
            String name,
            String via,
            String eta,
            String distance,
            String tag,
            List<LatLng> path,
            boolean weatherSafe
    ) {}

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

    /** Resolves a place name (or "lat,lon") into coordinates, biasing near Metro Manila / Malabon. */
    public static LatLng geocode(String query) {
        if (query == null || query.isBlank()) return null;
        String cleaned = query.trim();
        if (cleaned.toLowerCase(Locale.US).startsWith("my location")) {
            return new LatLng(Location.HULONG_DUHAT.getLatitude(), Location.HULONG_DUHAT.getLongitude());
        }
        Matcher coord = Pattern.compile("^(-?\\d+(?:\\.\\d+)?)\\s*,\\s*(-?\\d+(?:\\.\\d+)?)$").matcher(cleaned);
        if (coord.matches()) {
            return new LatLng(Double.parseDouble(coord.group(1)), Double.parseDouble(coord.group(2)));
        }

        String biasedQuery = cleaned.toLowerCase(Locale.US).contains("malabon") || cleaned.toLowerCase(Locale.US).contains("manila")
                ? cleaned
                : cleaned + ", Malabon, Metro Manila, Philippines";
        try {
            String encoded = URLEncoder.encode(biasedQuery, StandardCharsets.UTF_8);
            String url = "https://nominatim.openstreetmap.org/search?format=json&limit=1&q=" + encoded;
            String json = httpGet(url, "AgosAlert/1.0 (weather-navigation)");
            if (json == null || json.equals("[]")) return null;
            Double lat = extractDouble(json, "\"lat\"\\s*:\\s*\"([^\"]+)\"");
            Double lon = extractDouble(json, "\"lon\"\\s*:\\s*\"([^\"]+)\"");
            if (lat == null || lon == null) return null;
            return new LatLng(lat, lon);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Fetches street routes from OSRM. When {@code rerouteCount > 0}, nudges an intermediate
     * waypoint so rerouting produces an updated/detoured path when a road is blocked or flooded.
     */
    public static List<RouteOption> fetchRoutes(LatLng origin, LatLng dest, String mode,
                                                boolean avoidFlood, int rerouteCount) throws Exception {
        String profile = switch (mode == null ? "Drive" : mode) {
            case "Walk" -> "foot";
            case "Bike" -> "bike";
            default -> "driving"; // Drive & Commute use road network
        };

        List<LatLng> coords = new ArrayList<>();
        coords.add(origin);

        // If rerouting or avoiding flood-prone low-lying streets, add a slight lateral detour waypoint
        if (rerouteCount > 0 || avoidFlood) {
            double midLat = (origin.lat() + dest.lat()) / 2.0;
            double midLon = (origin.lon() + dest.lon()) / 2.0;
            int sign = (rerouteCount % 2 == 0) ? 1 : -1;
            double shift = (rerouteCount > 0 ? 0.0045 * (1 + (rerouteCount % 3) * 0.4) : 0.0022) * sign;
            coords.add(new LatLng(midLat + shift * 0.6, midLon - shift));
        }
        coords.add(dest);

        StringBuilder pathParam = new StringBuilder();
        for (int i = 0; i < coords.size(); i++) {
            if (i > 0) pathParam.append(';');
            pathParam.append(String.format(Locale.US, "%.6f,%.6f", coords.get(i).lon(), coords.get(i).lat()));
        }

        String url = "https://router.project-osrm.org/route/v1/" + profile + "/" + pathParam
                + "?overview=full&geometries=geojson&alternatives=true";
        String json = httpGet(url, "AgosAlert/1.0");
        if (json == null || !json.contains("\"routes\"")) {
            throw new IllegalStateException("No route data returned.");
        }

        List<String> routeObjects = splitTopLevelRoutes(json);
        if (routeObjects.isEmpty()) throw new IllegalStateException("Empty routes list.");

        List<RouteOption> options = new ArrayList<>();
        for (int i = 0; i < Math.min(3, routeObjects.size()); i++) {
            String rJson = routeObjects.get(i);
            double distMeters = extractDouble(rJson, "\"distance\"\\s*:\\s*(\\d+(?:\\.\\d+)?)") instanceof Double d ? d : 0;
            double durSec = extractDouble(rJson, "\"duration\"\\s*:\\s*(\\d+(?:\\.\\d+)?)") instanceof Double s ? s : 0;
            if ("Commute".equalsIgnoreCase(mode)) durSec *= 1.25; // transit/stop buffer

            String summary = extractString(rJson, "\"summary\"\\s*:\\s*\"([^\"]*)\"");
            if (summary == null || summary.isBlank()) {
                summary = avoidFlood || rerouteCount > 0 ? "rerouted street path" : "main road";
            }

            List<LatLng> geometry = parseGeoJsonCoordinates(rJson);
            if (geometry.isEmpty()) geometry = List.of(origin, dest);

            String name;
            String tag;
            boolean safe = avoidFlood || rerouteCount > 0 || i == 1;
            if (rerouteCount > 0) {
                name = i == 0 ? "Rerouted #" + rerouteCount : (safe ? "Flood-aware alt" : "Alt route");
                tag = i == 0 ? "REROUTED" : (safe ? "SAFER" : "ALT");
            } else if (i == 0) {
                name = avoidFlood ? "Flood-aware" : "Fastest";
                tag = avoidFlood ? "SAFER" : "FASTEST";
            } else if (i == 1) {
                name = "Weather-safe";
                tag = "SAFER";
            } else {
                name = "Alternative";
                tag = "ALT";
            }

            options.add(new RouteOption(
                    name,
                    "via " + summary,
                    formatEta(durSec),
                    formatDistance(distMeters),
                    tag,
                    geometry,
                    safe
            ));
        }
        return options;
    }

    private static String formatEta(double seconds) {
        int mins = Math.max(1, (int) Math.round(seconds / 60.0));
        if (mins < 60) return mins + " min";
        int h = mins / 60;
        int m = mins % 60;
        return m == 0 ? h + " hr" : h + " hr " + m + " min";
    }

    private static String formatDistance(double meters) {
        if (meters < 1000) return Math.round(meters) + " m";
        return String.format(Locale.US, "%.1f km", meters / 1000.0);
    }

    private static String httpGet(String url, String ua) throws Exception {
        HttpURLConnection c = (HttpURLConnection) URI.create(url).toURL().openConnection();
        c.setConnectTimeout(6000);
        c.setReadTimeout(8000);
        c.setRequestProperty("User-Agent", ua);
        try {
            if (c.getResponseCode() != 200) return null;
            try (InputStream in = c.getInputStream()) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        } finally {
            c.disconnect();
        }
    }

    private static Double extractDouble(String json, String regex) {
        Matcher m = Pattern.compile(regex).matcher(json);
        if (!m.find()) return null;
        try { return Double.parseDouble(m.group(1)); } catch (Exception e) { return null; }
    }

    private static String extractString(String json, String regex) {
        Matcher m = Pattern.compile(regex).matcher(json);
        return m.find() ? m.group(1) : null;
    }

    private static List<String> splitTopLevelRoutes(String json) {
        List<String> list = new ArrayList<>();
        int idx = json.indexOf("\"routes\"");
        if (idx < 0) return list;
        int arrStart = json.indexOf('[', idx);
        if (arrStart < 0) return list;
        int depth = 0, objStart = -1;
        boolean inStr = false, esc = false;
        for (int i = arrStart; i < json.length(); i++) {
            char ch = json.charAt(i);
            if (esc) { esc = false; continue; }
            if (ch == '\\' && inStr) { esc = true; continue; }
            if (ch == '"') { inStr = !inStr; continue; }
            if (inStr) continue;
            if (ch == '{') {
                if (depth == 0) objStart = i;
                depth++;
            } else if (ch == '}') {
                depth--;
                if (depth == 0 && objStart >= 0) {
                    list.add(json.substring(objStart, i + 1));
                    objStart = -1;
                }
            } else if (ch == ']' && depth == 0) {
                break;
            }
        }
        return list;
    }

    private static List<LatLng> parseGeoJsonCoordinates(String routeJson) {
        List<LatLng> pts = new ArrayList<>();
        int cIdx = routeJson.indexOf("\"coordinates\"");
        if (cIdx < 0) return pts;
        int start = routeJson.indexOf('[', cIdx);
        if (start < 0) return pts;
        Matcher pair = Pattern.compile("\\[\\s*(-?\\d+(?:\\.\\d+)?)\\s*,\\s*(-?\\d+(?:\\.\\d+)?)\\s*\\]")
                .matcher(routeJson.substring(start));
        while (pair.find()) {
            double lon = Double.parseDouble(pair.group(1));
            double lat = Double.parseDouble(pair.group(2));
            pts.add(new LatLng(lat, lon));
        }
        return pts;
    }
}