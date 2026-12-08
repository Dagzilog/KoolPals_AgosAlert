package agosalert.ui;

import agosalert.client.MapsApiClient;
import agosalert.model.Location;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

/**
 * Map card centred on ONE fixed location (Brgy. Hulong Duhat, Malabon City).
 * Uses Google Maps (Static Maps API) when GOOGLE_MAPS_API_KEY is set,
 * otherwise falls back to OpenStreetMap tiles so the app never shows a blank map.
 */
public class MapPanel extends GradientPanel {

    private static final int GOOGLE_ZOOM = 16;
    private static final int OSM_ZOOM = 16;
    private static final int TILE = 256;
    private static final int GRID = 5;
    private static final int CROP = 640;
    private static final ConcurrentHashMap<String, BufferedImage> TILE_CACHE = new ConcurrentHashMap<>();

    private final Location location;
    private final Canvas canvas = new Canvas();
    private final JLabel sourceLabel = new JLabel("Loading map...");
    private SwingWorker<Result, Void> worker;

    private RoutePreview route;

    private record Result(BufferedImage image, String source) {}

    /** Design-only route overlay (sample data). variant: 0 = fastest, 1 = weather-safe, 2 = shortest. */
    public record RoutePreview(String from, String to, String eta, String distance, int variant) {}

    public MapPanel(Location location) {
        this(location, "Malabon Map - Hulong Duhat");
    }

    public MapPanel(Location location, String heading) {
        super();
        setLayout(new BorderLayout(0, 10));
        this.location = location;
        setBorder(new EmptyBorder(16, 16, 16, 16));

        // same weather gradient as the forecast card, so both halves of the dashboard match
        AppState.addListener((d, theme, alerts) -> setTheme(theme), true);

        JLabel title = new JLabel(heading, SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 16));
        title.setForeground(Color.WHITE);

        sourceLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        sourceLabel.setForeground(new Color(255, 255, 255, 205));

        JButton open = new GlassButton("Open in Google Maps");
        open.setFont(new Font("SansSerif", Font.BOLD, 11));
        open.setPreferredSize(new Dimension(160, 30));
        open.addActionListener(e -> MapsApiClient.openInBrowser(location));

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(sourceLabel, BorderLayout.WEST);
        footer.add(open, BorderLayout.EAST);

        add(title, BorderLayout.NORTH);
        add(canvas, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);

        new javax.swing.Timer(70, e -> { if (isShowing()) canvas.pulse(); }).start();
        reloadMap();
    }

    /** Show / hide the sample route overlay (null hides it). */
    public void setRoutePreview(RoutePreview preview) {
        this.route = preview;
        canvas.repaint();
    }

    public void reloadMap() {
        if (worker != null && !worker.isDone()) worker.cancel(true);
        canvas.setImage(null);
        sourceLabel.setText("Loading map...");

        worker = new SwingWorker<>() {
            @Override
            protected Result doInBackground() {
                BufferedImage g = MapsApiClient.fetchStaticMap(location, GOOGLE_ZOOM);
                if (g != null) return new Result(g, "Map: Google Maps");
                BufferedImage osm = osmImage();
                if (osm != null) {
                    String why = MapsApiClient.hasApiKey() ? "Google unavailable" : "no Google API key set";
                    return new Result(osm, "Map: OpenStreetMap (" + why + ")");
                }
                return null;
            }

            @Override
            protected void done() {
                if (isCancelled()) return;
                try {
                    Result r = get();
                    if (r == null) {
                        sourceLabel.setText("Map unavailable - check connection");
                    } else {
                        canvas.setImage(r.image());
                        sourceLabel.setText(r.source());
                    }
                } catch (Exception e) {
                    sourceLabel.setText("Map unavailable - check connection");
                }
            }
        };
        worker.execute();
    }

    // ---------- OpenStreetMap fallback: stitch a 5x5 grid, crop 640x640 exactly centred on the pin ----------
    private BufferedImage osmImage() {
        double lat = location.getLatitude(), lon = location.getLongitude();
        double scale = Math.pow(2, OSM_ZOOM);
        double wx = (lon + 180.0) / 360.0 * scale * TILE;
        double rad = Math.toRadians(lat);
        double wy = (1.0 - Math.log(Math.tan(rad) + 1.0 / Math.cos(rad)) / Math.PI) / 2.0 * scale * TILE;

        int centerX = (int) Math.floor(wx / TILE), centerY = (int) Math.floor(wy / TILE);
        int startX = centerX - GRID / 2, startY = centerY - GRID / 2;

        BufferedImage stitched = new BufferedImage(GRID * TILE, GRID * TILE, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = stitched.createGraphics();
        g.setColor(new Color(226, 238, 242));
        g.fillRect(0, 0, stitched.getWidth(), stitched.getHeight());

        ExecutorService pool = Executors.newFixedThreadPool(6);
        try {
            List<Future<BufferedImage>> jobs = new ArrayList<>();
            for (int r = 0; r < GRID; r++)
                for (int c = 0; c < GRID; c++) {
                    final int tx = startX + c, ty = startY + r;
                    jobs.add(pool.submit(() -> tile(tx, ty)));
                }
            int ok = 0;
            for (int i = 0; i < jobs.size(); i++) {
                BufferedImage t = jobs.get(i).get();
                if (t != null) {
                    g.drawImage(t, (i % GRID) * TILE, (i / GRID) * TILE, null);
                    ok++;
                }
            }
            if (ok == 0) return null;
        } catch (Exception e) {
            return null;
        } finally {
            g.dispose();
            pool.shutdownNow();
        }

        int px = (int) Math.round(wx - startX * TILE), py = (int) Math.round(wy - startY * TILE);
        int x0 = Math.max(0, Math.min(px - CROP / 2, stitched.getWidth() - CROP));
        int y0 = Math.max(0, Math.min(py - CROP / 2, stitched.getHeight() - CROP));
        // marker stays at the exact image centre because x0/y0 are never clamped for a 5x5 grid
        return stitched.getSubimage(x0, y0, CROP, CROP);
    }

    private static BufferedImage tile(int x, int y) {
        String key = OSM_ZOOM + "/" + x + "/" + y;
        BufferedImage cached = TILE_CACHE.get(key);
        if (cached != null) return cached;
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) URI.create("https://tile.openstreetmap.org/" + key + ".png").toURL().openConnection();
            c.setRequestProperty("User-Agent", "AgosAlert/1.0 (school project)");
            c.setConnectTimeout(4000);
            c.setReadTimeout(5000);
            if (c.getResponseCode() != 200) return null;
            try (var in = c.getInputStream()) {
                BufferedImage img = ImageIO.read(in);
                if (img != null) TILE_CACHE.putIfAbsent(key, img);
                return img;
            }
        } catch (Exception e) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    // ---------- drawing ----------
    private class Canvas extends JPanel {
        private BufferedImage image;
        private int alpha = 60;
        private boolean growing = true;

        Canvas() {
            setOpaque(false);
            setPreferredSize(new Dimension(400, 400));
        }

        void setImage(BufferedImage img) { this.image = img; repaint(); }

        void pulse() {
            alpha += growing ? 12 : -12;
            if (alpha >= 140) growing = false;
            if (alpha <= 30) growing = true;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int w = getWidth(), h = getHeight();
            g.setClip(new RoundRectangle2D.Float(0, 0, w, h, 20, 20));

            if (image == null) {
                g.setColor(new Color(255, 255, 255, 40));
                g.fillRect(0, 0, w, h);
                RoutePreview rp0 = route;
                if (rp0 != null) {            // keep the route preview visible even without a map image
                    paintRoute(g, w, h, rp0);
                    marker(g, w / 2, h / 2, "A", new Color(16, 185, 129));
                    preview(g, w);
                } else {
                    g.setColor(new Color(255, 255, 255, 230));
                    g.setFont(new Font("SansSerif", Font.BOLD, 13));
                    String m = "Loading Hulong Duhat map...";
                    g.drawString(m, (w - g.getFontMetrics().stringWidth(m)) / 2, h / 2);
                }
                frame(g, w, h);
                g.dispose();
                return;
            }

            // "cover" scaling: fills the panel without stretching; the pin stays at the centre
            double s = Math.max((double) w / image.getWidth(), (double) h / image.getHeight());
            int dw = (int) Math.round(image.getWidth() * s), dh = (int) Math.round(image.getHeight() * s);
            g.drawImage(image, (w - dw) / 2, (h - dh) / 2, dw, dh, null);

            int mx = w / 2, my = h / 2;
            RoutePreview rp = route;
            if (rp != null) paintRoute(g, w, h, rp);

            g.setColor(new Color(239, 68, 68, alpha));
            g.fillOval(mx - 26, my - 26, 52, 52);
            g.setColor(new Color(220, 38, 38));
            g.fillOval(mx - 6, my - 6, 12, 12);
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2.2f));
            g.drawOval(mx - 8, my - 8, 16, 16);

            if (rp != null) {      // route mode: the pin becomes point A, no big label card
                marker(g, mx, my, "A", new Color(16, 185, 129));
                preview(g, w);
            }

            // label card (hidden while a route preview is shown)
            int bw = 180, bh = 44;
            int bx = Math.max(8, Math.min(mx + 20, w - bw - 8));
            int by = Math.max(8, my - bh - 14);
            if (rp == null) {
            g.setColor(new Color(15, 23, 42, 230));
            g.fillRoundRect(bx, by, bw, bh, 12, 12);
            g.setColor(new Color(56, 189, 248));
            g.drawRoundRect(bx, by, bw, bh, 12, 12);
            g.setFont(new Font("SansSerif", Font.BOLD, 11));
            g.setColor(Color.WHITE);
            g.drawString(location.getCity().toUpperCase(), bx + 11, by + 18);
            g.setColor(new Color(250, 204, 21));
            g.drawString(location.getName().toUpperCase(), bx + 11, by + 34);
            }

            if (source().contains("OpenStreetMap")) {
                String t = "© OpenStreetMap contributors";
                g.setFont(new Font("SansSerif", Font.PLAIN, 10));
                int tw = g.getFontMetrics().stringWidth(t);
                g.setColor(new Color(255, 255, 255, 225));
                g.fillRoundRect(8, h - 26, tw + 12, 18, 8, 8);
                g.setColor(new Color(51, 65, 85));
                g.drawString(t, 14, h - 13);
            }
            frame(g, w, h);
            g.dispose();
        }

        /** Thin glass outline so the map reads as inset in the gradient card. */
        private void frame(Graphics2D g, int w, int h) {
            g.setClip(null);
            g.setColor(new Color(255, 255, 255, 120));
            g.setStroke(new BasicStroke(1.5f));
            g.draw(new RoundRectangle2D.Float(0.75f, 0.75f, w - 1.5f, h - 1.5f, 20, 20));
        }

        // ----- design-only route overlay (no real routing: street-grid shapes drawn over the map) -----
        private final double[][][] SHAPES = {
                {{.50, .50}, {.50, .36}, {.80, .36}, {.80, .22}},                       // fastest
                {{.50, .50}, {.34, .50}, {.34, .22}, {.80, .22}},                       // weather-safe
                {{.50, .50}, {.66, .50}, {.66, .30}, {.80, .30}, {.80, .22}}            // shortest
        };

        private void paintRoute(Graphics2D g, int w, int h, RoutePreview r) {
            for (int v = 0; v < SHAPES.length; v++) {            // alternatives first (thin, dashed)
                if (v == r.variant()) continue;
                g.setColor(new Color(255, 255, 255, 150));
                g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{9f, 8f}, 0f));
                g.draw(roundedPath(SHAPES[v], w, h));
            }
            Path2D main = roundedPath(SHAPES[Math.max(0, Math.min(SHAPES.length - 1, r.variant()))], w, h);
            g.setStroke(new BasicStroke(11f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(255, 255, 255, 235));
            g.draw(main);
            g.setStroke(new BasicStroke(6.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(r.variant() == 1 ? new Color(16, 185, 129) : new Color(37, 99, 235));
            g.draw(main);

            double[][] pts = SHAPES[Math.max(0, Math.min(SHAPES.length - 1, r.variant()))];
            double[] end = pts[pts.length - 1];
            marker(g, (int) (end[0] * w), (int) (end[1] * h), "B", new Color(239, 68, 68));

            // ETA chip on the middle of the route
            double[] mid = pts[pts.length / 2];
            String t = r.eta() + "  •  " + r.distance();
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            int tw = g.getFontMetrics().stringWidth(t) + 20;
            int cx = (int) (mid[0] * w) - tw / 2, cy = (int) (mid[1] * h) - 34;
            cx = Math.max(8, Math.min(cx, w - tw - 8));
            g.setColor(new Color(15, 23, 42, 235));
            g.fillRoundRect(cx, cy, tw, 24, 14, 14);
            g.setColor(Color.WHITE);
            g.drawString(t, cx + 10, cy + 16);
        }

        private Path2D roundedPath(double[][] p, int w, int h) {
            Path2D path = new Path2D.Double();
            double r = 16;
            path.moveTo(p[0][0] * w, p[0][1] * h);
            for (int i = 1; i < p.length - 1; i++) {
                double px = p[i - 1][0] * w, py = p[i - 1][1] * h;
                double cx = p[i][0] * w, cy = p[i][1] * h;
                double nx = p[i + 1][0] * w, ny = p[i + 1][1] * h;
                double l1 = Math.hypot(cx - px, cy - py), l2 = Math.hypot(nx - cx, ny - cy);
                double rr = Math.min(r, Math.min(l1, l2) / 2);
                path.lineTo(cx - (cx - px) / l1 * rr, cy - (cy - py) / l1 * rr);
                path.quadTo(cx, cy, cx + (nx - cx) / l2 * rr, cy + (ny - cy) / l2 * rr);
            }
            path.lineTo(p[p.length - 1][0] * w, p[p.length - 1][1] * h);
            return path;
        }

        private void marker(Graphics2D g, int x, int y, String letter, Color c) {
            g.setColor(new Color(0, 0, 0, 50));
            g.fillOval(x - 14, y - 12, 28, 28);
            g.setColor(Color.WHITE);
            g.fillOval(x - 15, y - 15, 30, 30);
            g.setColor(c);
            g.fillOval(x - 11, y - 11, 22, 22);
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 13));
            g.drawString(letter, x - g.getFontMetrics().stringWidth(letter) / 2, y + 5);
        }

        private void preview(Graphics2D g, int w) {
            String t = "ROUTE PREVIEW  •  SAMPLE DATA";
            g.setFont(new Font("SansSerif", Font.BOLD, 10));
            int tw = g.getFontMetrics().stringWidth(t) + 18;
            g.setColor(new Color(15, 23, 42, 215));
            g.fillRoundRect(10, 10, tw, 22, 12, 12);
            g.setColor(new Color(250, 204, 21));
            g.drawString(t, 19, 25);
        }

        private String source() { return sourceLabel.getText(); }
    }
}
