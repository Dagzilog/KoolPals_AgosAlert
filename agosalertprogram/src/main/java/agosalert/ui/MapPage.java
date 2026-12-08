package agosalert.ui;

import agosalert.client.MapsApiClient;
import agosalert.client.MapsApiClient.LatLng;
import agosalert.client.MapsApiClient.RouteOption;
import agosalert.model.Location;
import agosalert.model.WeatherAlert.Level;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Map & Navigation page with live street routing and rerouting.
 */
public class MapPage extends JPanel {

    private static final Color PAGE_BG = new Color(224, 242, 254);

    private static final String[] MODE_NAMES = {"Drive", "Commute", "Walk", "Bike"};

    private final GradientPanel planner = new GradientPanel();
    private final MapPanel map = new MapPanel(Location.HULONG_DUHAT, "Route Map");
    private final GlassField from = new GlassField("Choose starting point");
    private final GlassField to = new GlassField("Where to?");
    private final GlassButton[] modes = new GlassButton[4];
    private final Toggle avoidFlood = new Toggle("Avoid flood-prone roads", true);
    private final Toggle avoidTolls = new Toggle("Avoid tolls", false);
    private final GlassButton go = new GlassButton("Find Route");
    private final GlassButton rerouteBtn = new GlassButton("Reroute");
    private final JPanel results = new JPanel();
    private final JLabel note = UiKit.label(" ", Font.PLAIN, 11, new Color(255, 255, 255, 200));

    private int selectedMode = 0;
    private int selectedRoute = -1;
    private int rerouteCount = 0;
    private boolean hasActiveRoute = false;
    private String destination = "";
    private List<RouteOption> currentOptions = List.of();
    private SwingWorker<List<RouteOption>, Void> routeWorker;

    public MapPage() {
        super(new GridBagLayout());
        setBackground(PAGE_BG);
        setBorder(new EmptyBorder(18, 18, 18, 18));

        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.BOTH;
        gc.weighty = 1;
        gc.insets = new Insets(0, 0, 0, 9);
        gc.gridx = 0; gc.weightx = 0.36;
        add(buildPlanner(), gc);
        gc.insets = new Insets(0, 9, 0, 0);
        gc.gridx = 1; gc.weightx = 0.64;
        add(map, gc);

        AppState.addListener((d, theme, alerts) -> planner.setTheme(theme), true);
        go.addActionListener(e -> {
            rerouteCount = 0;
            requestRoute(false);
        });
        rerouteBtn.addActionListener(e -> {
            rerouteCount++;
            requestRoute(true);
        });
        to.addActionListener(e -> {
            rerouteCount = 0;
            requestRoute(false);
        });
    }

    // ------------------------------------------------------------------ layout

    private JComponent buildPlanner() {
        planner.setLayout(new BorderLayout());
        planner.setBorder(new EmptyBorder(18, 20, 16, 14));

        UiKit.VPanel col = new UiKit.VPanel();
        col.add(UiKit.left(UiKit.label("Navigation", Font.BOLD, 19, Color.WHITE)));
        col.add(Box.createVerticalStrut(2));
        col.add(UiKit.left(UiKit.label("Plan a trip or reroute around disruptions", Font.PLAIN, 12, new Color(255, 255, 255, 215))));
        col.add(Box.createVerticalStrut(14));

        from.setText("My location – " + Location.HULONG_DUHAT.getName());
        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1; c.gridx = 0; c.gridy = 0;
        fields.add(withDot(from, new Color(16, 185, 129)), c);
        c.gridy = 1; c.insets = new Insets(8, 0, 0, 0);
        fields.add(withDot(to, new Color(239, 68, 68)), c);
        c.gridx = 1; c.gridy = 0; c.gridheight = 2; c.weightx = 0; c.insets = new Insets(0, 8, 0, 0);
        c.fill = GridBagConstraints.VERTICAL;
        SwapButton swap = new SwapButton();
        swap.addActionListener(e -> {
            String a = from.getText();
            from.setText(to.getText());
            to.setText(a);
            if (hasActiveRoute) requestRoute(rerouteCount > 0);
        });
        fields.add(swap, c);
        fields.setMaximumSize(new Dimension(Integer.MAX_VALUE, 92));
        col.add(UiKit.left(fields));

        col.add(UiKit.section("TRAVEL MODE"));
        JPanel chips = new JPanel(new GridLayout(1, 4, 6, 0));
        chips.setOpaque(false);
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            modes[i] = new GlassButton(MODE_NAMES[i]);
            modes[i].setFont(new Font("SansSerif", Font.BOLD, 11));
            modes[i].addActionListener(e -> pickMode(idx));
            chips.add(modes[i]);
        }
        pickMode(0);
        chips.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        col.add(UiKit.left(chips));

        col.add(Box.createVerticalStrut(10));
        avoidFlood.setOnToggle(() -> {
            if (hasActiveRoute) requestRoute(true);
        });
        col.add(UiKit.left(avoidFlood));
        col.add(Box.createVerticalStrut(4));
        col.add(UiKit.left(avoidTolls));
        col.add(Box.createVerticalStrut(12));

        JPanel actionRow = new JPanel(new GridLayout(1, 2, 8, 0));
        actionRow.setOpaque(false);
        actionRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        go.setPreferredSize(new Dimension(120, 40));
        rerouteBtn.setPreferredSize(new Dimension(100, 40));
        rerouteBtn.setEnabled(false);
        actionRow.add(go);
        actionRow.add(rerouteBtn);
        col.add(UiKit.left(actionRow));

        col.add(UiKit.section("ROUTE OPTIONS"));
        results.setOpaque(false);
        results.setLayout(new BoxLayout(results, BoxLayout.Y_AXIS));
        col.add(UiKit.left(results));
        showEmptyState();

        col.add(Box.createVerticalStrut(8));
        col.add(UiKit.left(note));

        planner.add(UiKit.scroll(col), BorderLayout.CENTER);
        return planner;
    }

    private static JComponent withDot(GlassField f, Color dot) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setOpaque(false);
        JComponent d = new JComponent() {
            { setPreferredSize(new Dimension(18, 40)); }
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(Color.WHITE);
                g.fillOval(2, getHeight() / 2 - 8, 16, 16);
                g.setColor(dot);
                g.fillOval(5, getHeight() / 2 - 5, 10, 10);
                g.dispose();
            }
        };
        p.add(d, BorderLayout.WEST);
        p.add(f, BorderLayout.CENTER);
        return p;
    }

    private void pickMode(int idx) {
        selectedMode = idx;
        for (int i = 0; i < modes.length; i++) modes[i].setSelectedLook(i == idx);
        if (hasActiveRoute) requestRoute(rerouteCount > 0);
    }

    // ------------------------------------------------------------------ routing & rerouting

    private void showEmptyState() {
        results.removeAll();
        JLabel l = UiKit.label("Enter a destination and press Find Route.", Font.PLAIN, 12, new Color(255, 255, 255, 200));
        l.setBorder(new EmptyBorder(4, 4, 4, 0));
        results.add(UiKit.left(l));
        note.setText(" ");
        results.revalidate();
        results.repaint();
    }

    private void requestRoute(boolean isReroute) {
        if (routeWorker != null && !routeWorker.isDone()) routeWorker.cancel(true);

        final String originText = from.getText().trim().isEmpty()
                ? Location.HULONG_DUHAT.getName()
                : from.getText().trim();
        destination = to.getText().trim().isEmpty()
                ? "Malabon City Hall"
                : to.getText().trim();
        final String mode = MODE_NAMES[selectedMode];
        final boolean floodSafe = avoidFlood.isOn();
        final int rCount = rerouteCount;

        go.setEnabled(false);
        rerouteBtn.setEnabled(false);
        go.setText(isReroute ? "Rerouting..." : "Routing...");
        note.setText(isReroute
                ? "Recalculating alternative route (reroute #" + rCount + ")..."
                : "Finding street routes to " + destination + "...");

        routeWorker = new SwingWorker<>() {
            @Override
            protected List<RouteOption> doInBackground() throws Exception {
                LatLng start = MapsApiClient.geocode(originText);
                if (start == null) {
                    start = new LatLng(Location.HULONG_DUHAT.getLatitude(), Location.HULONG_DUHAT.getLongitude());
                }
                LatLng end = MapsApiClient.geocode(destination);
                if (end == null) {
                    end = new LatLng(14.6625, 120.9567); // Malabon City Hall fallback
                }
                return MapsApiClient.fetchRoutes(start, end, mode, floodSafe, rCount);
            }

            @Override
            protected void done() {
                go.setEnabled(true);
                go.setText("Find Route");
                rerouteBtn.setEnabled(true);
                if (isCancelled()) return;

                try {
                    currentOptions = get();
                    hasActiveRoute = true;
                    showResults(0, isReroute, null);
                } catch (Exception ex) {
                    hasActiveRoute = true;
                    currentOptions = List.of();
                    showResults(0, isReroute, "Live routing unavailable — showing estimated path.");
                }
            }
        };
        routeWorker.execute();
    }

    private void showResults(int pick, boolean rerouted, String fallbackMsg) {
        selectedRoute = pick;
        results.removeAll();
        Level lv = AppState.level();
        String alertWarn = lv == Level.NORMAL ? null
                : (lv == Level.RED ? "Red alert in effect: avoid travel if possible"
                : "Weather advisory active: expect delays");

        List<RouteOption> displayList = currentOptions.isEmpty() ? defaultFallbackOptions() : currentOptions;
        int idxPick = Math.max(0, Math.min(displayList.size() - 1, pick));

        for (int i = 0; i < displayList.size(); i++) {
            RouteOption opt = displayList.get(i);
            String cardWarn = opt.weatherSafe() ? "Detours around flood-prone streets" : alertWarn;
            RouteCard rc = new RouteCard(opt, i == idxPick, cardWarn, lv);
            final int idx = i;
            rc.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { showResults(idx, rerouted, fallbackMsg); }
            });
            results.add(UiKit.left(rc));
            results.add(Box.createVerticalStrut(6));
        }

        RouteOption chosen = displayList.get(idxPick);
        List<List<LatLng>> alts = new ArrayList<>();
        for (int i = 0; i < displayList.size(); i++) {
            if (i != idxPick && displayList.get(i).path() != null && displayList.get(i).path().size() >= 2) {
                alts.add(displayList.get(i).path());
            }
        }

        map.setRoutePreview(new MapPanel.RoutePreview(
                from.getText(),
                destination,
                chosen.eta(),
                chosen.distance(),
                idxPick,
                chosen.weatherSafe(),
                rerouted,
                chosen.path(),
                alts
        ));

        String statusLine = fallbackMsg != null
                ? fallbackMsg
                : (rerouted
                        ? "Rerouted #" + rerouteCount + " (" + MODE_NAMES[selectedMode] + ") to " + escape(destination) + "."
                        : MODE_NAMES[selectedMode] + " route to " + escape(destination) + ".");
        note.setText("<html>" + statusLine + "<br>Click Reroute anytime to compute a fresh detour.</html>");
        results.revalidate();
        results.repaint();
    }

    private List<RouteOption> defaultFallbackOptions() {
        return List.of(
                new RouteOption("Fastest", "via main road", "18 min", "6.2 km", "FASTEST", List.of(), false),
                new RouteOption("Weather-safe", "avoids low-lying streets", "23 min", "7.4 km", "SAFER", List.of(), true),
                new RouteOption("Shortest", "via side streets", "21 min", "5.6 km", "SHORTEST", List.of(), false)
        );
    }

    private static String escape(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    // ------------------------------------------------------------------ small components

    private static class GlassField extends JTextField {
        private final String hint;

        GlassField(String hint) {
            this.hint = hint;
            setOpaque(false);
            setForeground(Color.WHITE);
            setCaretColor(Color.WHITE);
            setFont(new Font("SansSerif", Font.PLAIN, 13));
            setBorder(new EmptyBorder(0, 14, 0, 12));
            setPreferredSize(new Dimension(200, 40));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(255, 255, 255, hasFocus() ? 70 : 44));
            g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 18, 18));
            g.setColor(new Color(255, 255, 255, hasFocus() ? 200 : 100));
            g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 18, 18));
            g.dispose();
            super.paintComponent(g0);
            if (getText().isEmpty()) {
                Graphics2D h = (Graphics2D) g0.create();
                h.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                h.setColor(new Color(255, 255, 255, 150));
                h.setFont(getFont());
                h.drawString(hint, getInsets().left, (getHeight() + h.getFontMetrics().getAscent() - h.getFontMetrics().getDescent()) / 2);
                h.dispose();
            }
        }
    }

    private static class SwapButton extends JButton {
        SwapButton() {
            setPreferredSize(new Dimension(38, 40));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Swap start and destination");
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            int d = Math.min(w, 38);
            g.setColor(new Color(255, 255, 255, getModel().isRollover() ? 80 : 50));
            g.fillOval((w - d) / 2, h / 2 - d / 2, d, d);
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int cx = w / 2, cy = h / 2;
            g.draw(new Line2D.Double(cx - 5, cy - 7, cx - 5, cy + 7));
            g.draw(new Line2D.Double(cx - 5, cy - 7, cx - 9, cy - 3));
            g.draw(new Line2D.Double(cx - 5, cy - 7, cx - 1, cy - 3));
            g.draw(new Line2D.Double(cx + 5, cy + 7, cx + 5, cy - 7));
            g.draw(new Line2D.Double(cx + 5, cy + 7, cx + 1, cy + 3));
            g.draw(new Line2D.Double(cx + 5, cy + 7, cx + 9, cy + 3));
            g.dispose();
        }
    }

    private static class Toggle extends JComponent {
        private final String label;
        private boolean on;
        private Runnable onToggle = () -> {};

        Toggle(String label, boolean on) {
            this.label = label;
            this.on = on;
            setPreferredSize(new Dimension(300, 28));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    Toggle.this.on = !Toggle.this.on;
                    repaint();
                    onToggle.run();
                }
            });
        }

        boolean isOn() { return on; }
        void setOnToggle(Runnable r) { this.onToggle = r == null ? () -> {} : r; }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int h = getHeight();
            g.setColor(on ? new Color(16, 185, 129) : new Color(255, 255, 255, 70));
            g.fill(new RoundRectangle2D.Float(4, h / 2f - 10, 38, 20, 20, 20));
            g.setColor(Color.WHITE);
            g.fillOval(on ? 24 : 7, h / 2 - 7, 14, 14);
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g.drawString(label, 52, h / 2 + 4);
            g.dispose();
        }
    }

    private static class RouteCard extends JComponent {
        private final RouteOption opt;
        private final boolean selected;
        private final String warning;
        private final Level level;
        private final boolean safeNote;

        RouteCard(RouteOption opt, boolean selected, String warning, Level level) {
            this.opt = opt;
            this.selected = selected;
            this.warning = warning;
            this.level = level;
            this.safeNote = opt.weatherSafe();
            setPreferredSize(new Dimension(300, warning == null ? 62 : 82));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, warning == null ? 62 : 82));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();

            g.setColor(new Color(255, 255, 255, selected ? 78 : 36));
            g.fill(new RoundRectangle2D.Float(0, 0, w, h, 18, 18));
            g.setColor(new Color(255, 255, 255, selected ? 210 : 70));
            g.setStroke(new BasicStroke(selected ? 2f : 1f));
            g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, 18, 18));

            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 22));
            g.drawString(opt.eta(), 16, 31);
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g.setColor(new Color(255, 255, 255, 215));
            g.drawString(opt.distance() + "  •  " + opt.name(), 16, 49);

            g.setFont(new Font("SansSerif", Font.BOLD, 9));
            int tw = g.getFontMetrics().stringWidth(opt.tag()) + 14;
            g.setColor(safeNote ? new Color(16, 185, 129) : new Color(255, 255, 255, 70));
            g.fill(new RoundRectangle2D.Float(w - tw - 12, 12, tw, 18, 12, 12));
            g.setColor(Color.WHITE);
            g.drawString(opt.tag(), w - tw - 5, 25);

            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            g.setColor(new Color(186, 230, 253));
            String via = UiKit.ellipsize(opt.via(), g.getFontMetrics(), Math.max(40, w - 190));
            g.drawString(via, w - 12 - g.getFontMetrics().stringWidth(via), 49);

            if (warning != null) {
                Color c = safeNote ? new Color(16, 185, 129) : AlertStyle.color(level);
                g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 60));
                g.fill(new RoundRectangle2D.Float(12, h - 28, w - 24, 20, 12, 12));
                g.setColor(Color.WHITE);
                g.setFont(new Font("SansSerif", Font.BOLD, 10));
                g.drawString(UiKit.ellipsize(warning, g.getFontMetrics(), w - 44), 22, h - 14);
            }
            g.dispose();
        }
    }
}