package agosalert.ui;

import agosalert.model.Location;
import agosalert.model.WeatherAlert.Level;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Map & Navigation page. DESIGN ONLY for now: the planner on the left and the route preview on the map
 * show sample data. Real path-finding / re-routing plugs in later at {@link #findRoute()}.
 */
public class MapPage extends JPanel {

    private static final Color PAGE_BG = new Color(224, 242, 254);

    private record Sample(String name, String via, String eta, String distance, String tag, int variant) {}

    private static final Sample[] SAMPLES = {
            new Sample("Fastest", "via main road", "18 min", "6.2 km", "FASTEST", 0),
            new Sample("Weather-safe", "avoids low-lying streets", "23 min", "7.4 km", "SAFER", 1),
            new Sample("Shortest", "via side streets", "21 min", "5.6 km", "SHORTEST", 2)
    };

    private final GradientPanel planner = new GradientPanel();
    private final MapPanel map = new MapPanel(Location.HULONG_DUHAT, "Route Map");
    private final GlassField from = new GlassField("Choose starting point");
    private final GlassField to = new GlassField("Where to?");
    private final GlassButton[] modes = new GlassButton[4];
    private final Toggle avoidFlood = new Toggle("Avoid flood-prone roads", true);
    private final Toggle avoidTolls = new Toggle("Avoid tolls", false);
    private final GlassButton go = new GlassButton("Find Route");
    private final JPanel results = new JPanel();
    private final JLabel note = UiKit.label(" ", Font.PLAIN, 11, new Color(255, 255, 255, 200));
    private int selectedRoute = -1;
    private String destination = "";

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
        go.addActionListener(e -> findRoute());
        to.addActionListener(e -> findRoute());
    }

    // ------------------------------------------------------------------ layout

    private JComponent buildPlanner() {
        planner.setLayout(new BorderLayout());
        planner.setBorder(new EmptyBorder(18, 20, 16, 14));

        UiKit.VPanel col = new UiKit.VPanel();
        col.add(UiKit.left(UiKit.label("Navigation", Font.BOLD, 19, Color.WHITE)));
        col.add(Box.createVerticalStrut(2));
        col.add(UiKit.left(UiKit.label("Plan a trip from one place to another", Font.PLAIN, 12, new Color(255, 255, 255, 215))));
        col.add(Box.createVerticalStrut(14));

        // from / swap / to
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
        });
        fields.add(swap, c);
        fields.setMaximumSize(new Dimension(Integer.MAX_VALUE, 92));
        col.add(UiKit.left(fields));

        // travel mode chips
        col.add(UiKit.section("TRAVEL MODE"));
        JPanel chips = new JPanel(new GridLayout(1, 4, 6, 0));
        chips.setOpaque(false);
        String[] names = {"Drive", "Commute", "Walk", "Bike"};
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            modes[i] = new GlassButton(names[i]);
            modes[i].setFont(new Font("SansSerif", Font.BOLD, 11));
            modes[i].addActionListener(e -> pickMode(idx));
            chips.add(modes[i]);
        }
        pickMode(0);
        chips.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        col.add(UiKit.left(chips));

        col.add(Box.createVerticalStrut(10));
        col.add(UiKit.left(avoidFlood));
        col.add(Box.createVerticalStrut(4));
        col.add(UiKit.left(avoidTolls));
        col.add(Box.createVerticalStrut(12));

        go.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        col.add(UiKit.left(go));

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
        for (int i = 0; i < modes.length; i++) modes[i].setSelectedLook(i == idx);
    }

    // ------------------------------------------------------------------ sample output (no real routing yet)

    private void showEmptyState() {
        results.removeAll();
        JLabel l = UiKit.label("Enter a destination and press Find Route.", Font.PLAIN, 12, new Color(255, 255, 255, 200));
        l.setBorder(new EmptyBorder(4, 4, 4, 0));
        results.add(UiKit.left(l));
        note.setText(" ");
        results.revalidate();
        results.repaint();
    }

    /** TODO (later): call the routing service here and replace SAMPLES with real results. */
    private void findRoute() {
        destination = to.getText().trim().isEmpty() ? "Malabon City Hall" : to.getText().trim();
        showResults(0);
    }

    private void showResults(int pick) {
        selectedRoute = pick;
        results.removeAll();
        Level lv = AppState.level();
        String warn = lv == Level.NORMAL ? null
                : (lv == Level.RED ? "Red alert in effect: avoid travel if possible"
                : "Weather advisory active: expect delays");

        for (int i = 0; i < SAMPLES.length; i++) {
            RouteCard rc = new RouteCard(SAMPLES[i], i == pick, i == 1 ? "Skips streets that flood first" : warn, lv);
            final int idx = i;
            rc.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { showResults(idx); }
            });
            results.add(UiKit.left(rc));
            results.add(Box.createVerticalStrut(6));
        }
        Sample s = SAMPLES[pick];
        map.setRoutePreview(new MapPanel.RoutePreview(from.getText(), destination, s.eta(), s.distance(), s.variant()));
        note.setText("<html>To: " + escape(destination) + "<br>Preview only – sample times and distances. Real navigation comes later.</html>");
        results.revalidate();
        results.repaint();
    }

    private static String escape(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    // ------------------------------------------------------------------ small components

    /** Translucent text field with placeholder. */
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

    /** Round swap-places button drawn with two arrows. */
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
            g.draw(new Line2D.Double(cx - 5, cy - 7, cx - 5, cy + 7));       // up/down arrows
            g.draw(new Line2D.Double(cx - 5, cy - 7, cx - 9, cy - 3));
            g.draw(new Line2D.Double(cx - 5, cy - 7, cx - 1, cy - 3));
            g.draw(new Line2D.Double(cx + 5, cy + 7, cx + 5, cy - 7));
            g.draw(new Line2D.Double(cx + 5, cy + 7, cx + 1, cy + 3));
            g.draw(new Line2D.Double(cx + 5, cy + 7, cx + 9, cy + 3));
            g.dispose();
        }
    }

    /** Glass switch with a label (visual only for now). */
    private static class Toggle extends JComponent {
        private final String label;
        private boolean on;

        Toggle(String label, boolean on) {
            this.label = label;
            this.on = on;
            setPreferredSize(new Dimension(300, 28));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { Toggle.this.on = !Toggle.this.on; repaint(); }
            });
        }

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

    /** One sample route: name, via, ETA, distance and an optional weather note. */
    private static class RouteCard extends JComponent {
        private final Sample s;
        private final boolean selected;
        private final String warning;
        private final Level level;
        private final boolean safeNote;

        RouteCard(Sample s, boolean selected, String warning, Level level) {
            this.s = s;
            this.selected = selected;
            this.warning = warning;
            this.level = level;
            this.safeNote = s.variant() == 1;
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
            g.drawString(s.eta(), 16, 31);
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g.setColor(new Color(255, 255, 255, 215));
            g.drawString(s.distance() + "  •  " + s.name(), 16, 49);

            // tag chip (top right)
            g.setFont(new Font("SansSerif", Font.BOLD, 9));
            int tw = g.getFontMetrics().stringWidth(s.tag()) + 14;
            g.setColor(safeNote ? new Color(16, 185, 129) : new Color(255, 255, 255, 70));
            g.fill(new RoundRectangle2D.Float(w - tw - 12, 12, tw, 18, 12, 12));
            g.setColor(Color.WHITE);
            g.drawString(s.tag(), w - tw - 5, 25);

            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            g.setColor(new Color(186, 230, 253));
            String via = UiKit.ellipsize(s.via(), g.getFontMetrics(), Math.max(40, w - 190));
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
