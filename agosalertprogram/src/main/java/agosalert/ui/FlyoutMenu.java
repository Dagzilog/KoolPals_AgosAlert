package agosalert.ui;

import agosalert.model.WeatherAlert;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.*;
import java.util.function.Consumer;

/**
 * Left flyout: a slim icon rail that slides open (over the page) into a labelled menu.
 * It uses the same fading weather gradient as the forecast card.
 */
public class FlyoutMenu extends JPanel {

    public static final int RAIL_W = 90;        // collapsed width, including the 18px page margin
    public static final int OPEN_W = 268;       // expanded width

    public enum Page { HOME, WEATHER, MAP, USERS }

    private final GradientPanel body = new GradientPanel();
    private final NavItem home, weather, map, users;
    private final Burger burger = new Burger();
    private final Consumer<Page> onNavigate;
    private final Runnable onWidthChanged;
    private final javax.swing.Timer anim;

    private static final double ANIM_MS = 220;

    private double openness = 0;       // 0 = rail, 1 = fully open
    private double animFrom = 0;
    private long animStart;
    private boolean wantOpen = false;
    private Page current = Page.HOME;

    public FlyoutMenu(String username, String role, boolean isAdmin, Consumer<Page> onNavigate, Runnable onWidthChanged, Runnable onLogout) {
        super(new BorderLayout());
        this.onNavigate = onNavigate;
        this.onWidthChanged = onWidthChanged;
        setOpaque(false);
        setBorder(new EmptyBorder(18, 18, 18, 0));

        body.setLayout(new BorderLayout());
        body.setBorder(new EmptyBorder(14, 10, 14, 10));
        add(body, BorderLayout.CENTER);
        // ---- top: burger + brand ----
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(burger, BorderLayout.WEST);
        top.add(new Brand(), BorderLayout.CENTER);
        top.setPreferredSize(new Dimension(10, 52));
        body.add(top, BorderLayout.NORTH);

        // ---- middle: nav items ----
        home = new NavItem("Home", Page.HOME);
        weather = new NavItem("Weather", Page.WEATHER);
        map = new NavItem("Map & Navigation", Page.MAP);
        users = new NavItem("Manage Accounts", Page.USERS);
        JPanel items = new JPanel();
        items.setOpaque(false);
        items.setLayout(new BoxLayout(items, BoxLayout.Y_AXIS));
        items.setBorder(new EmptyBorder(18, 0, 0, 0));
        NavItem[] navItems = isAdmin ? new NavItem[]{home, weather, map, users} : new NavItem[]{home, weather, map};
        for (NavItem n : navItems) {
            n.setAlignmentX(Component.LEFT_ALIGNMENT);
            items.add(n);
            items.add(Box.createVerticalStrut(8));
        }
        body.add(items, BorderLayout.CENTER);

        // ---- bottom: who is logged in ----
        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        LogoutItem logout = new LogoutItem(onLogout);
        logout.setAlignmentX(Component.LEFT_ALIGNMENT);
        UserChip chip = new UserChip(username, role);
        chip.setAlignmentX(Component.LEFT_ALIGNMENT);
        bottom.add(logout);
        bottom.add(Box.createVerticalStrut(6));
        bottom.add(chip);
        body.add(bottom, BorderLayout.SOUTH);

        home.selected = true;
        AppState.addListener((d, theme, alerts) -> {
            body.setTheme(theme);
            weather.setBadge(AppState.level());
        }, true);
        burger.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { toggle(); }
        });

        // time-based slide (~220 ms) so it always finishes on schedule, even if a frame is slow to paint
        anim = new javax.swing.Timer(15, e -> {
            double target = wantOpen ? 1 : 0;
            double t = Math.min(1.0, (System.nanoTime() - animStart) / (ANIM_MS * 1_000_000.0));
            double eased = 1 - Math.pow(1 - t, 3);
            openness = animFrom + (target - animFrom) * eased;
            if (t >= 1.0) {
                openness = target;
                ((javax.swing.Timer) e.getSource()).stop();
            }
            FlyoutMenu.this.onWidthChanged.run();
            repaint();
        });
    }

    /** Current animated width of the flyout in pixels. */
    public int currentWidth() { return (int) Math.round(RAIL_W + (OPEN_W - RAIL_W) * openness); }

    public double openness() { return openness; }
    public boolean isOpen() { return wantOpen; }

    public void toggle() { setOpen(!wantOpen); }

    public void setOpen(boolean open) {
        wantOpen = open;
        animFrom = openness;
        animStart = System.nanoTime();
        anim.restart();
    }

    public void select(Page p) {
        current = p;
        home.selected = p == Page.HOME;
        weather.selected = p == Page.WEATHER;
        map.selected = p == Page.MAP;
        users.selected = p == Page.USERS;
        repaint();
    }

    // =============================================================== pieces

    /** Hamburger / close icon. */
    private class Burger extends JComponent {
        private boolean hover;

        Burger() {
            setPreferredSize(new Dimension(52, 52));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(255, 255, 255, hover ? 70 : 40));
            g.fill(new RoundRectangle2D.Float(2, 2, 48, 48, 18, 18));
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            double k = openness;               // morph: three bars -> X
            double cx = 26, cy = 26;
            // top bar rotates into one diagonal, bottom bar into the other, middle fades
            Graphics2D t = (Graphics2D) g.create();
            t.rotate(Math.toRadians(45 * k), cx, cy);
            t.draw(new Line2D.Double(cx - 9, cy - 7 * (1 - k), cx + 9, cy - 7 * (1 - k)));
            t.dispose();
            Graphics2D b = (Graphics2D) g.create();
            b.rotate(Math.toRadians(-45 * k), cx, cy);
            b.draw(new Line2D.Double(cx - 9, cy + 7 * (1 - k), cx + 9, cy + 7 * (1 - k)));
            b.dispose();
            g.setColor(new Color(255, 255, 255, (int) (255 * (1 - k))));
            g.draw(new Line2D.Double(cx - 9, cy, cx + 9, cy));
            g.dispose();
        }
    }

    /** Logo + app name, visible once the flyout opens. */
    private class Brand extends JComponent {
        @Override
        protected void paintComponent(Graphics g0) {
            double k = Math.max(0, (openness - 0.45) / 0.55);
            if (k <= 0) return;
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) k));
            WeatherIcon.paint(g, 2, true, 8, 7, 38);
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 19));
            g.drawString("AgosAlert", 54, 25);
            g.setColor(new Color(255, 255, 255, 190));
            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            g.drawString("Weather & flood watch", 54, 40);
            g.dispose();
        }
    }

    /** One menu row: vector icon + label (+ alert badge on Weather). */
    private class NavItem extends JComponent {
        final String label;
        final Page page;
        boolean selected, hover;
        WeatherAlert.Level badge = WeatherAlert.Level.NORMAL;

        NavItem(String label, Page page) {
            this.label = label;
            this.page = page;
            setPreferredSize(new Dimension(10, 50));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(label);
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                @Override public void mouseClicked(MouseEvent e) {
                    select(page);
                    FlyoutMenu.this.onNavigate.accept(page);
                    setOpen(false);
                }
            });
        }

        void setBadge(WeatherAlert.Level l) { badge = l; repaint(); }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();

            if (selected || hover) {
                g.setColor(new Color(255, 255, 255, selected ? 70 : 38));
                g.fill(new RoundRectangle2D.Float(0, 0, w, h, 18, 18));
                if (selected) {
                    g.setColor(new Color(255, 255, 255, 130));
                    g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, 18, 18));
                    g.setColor(Color.WHITE);
                    g.fill(new RoundRectangle2D.Float(0, 13, 4, h - 26, 4, 4));
                }
            }

            // icon box (always visible, centred in the rail)
            int ix = 13, iy = (h - 24) / 2;
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (page) {
                case HOME -> drawHome(g, ix, iy);
                case WEATHER -> drawCloud(g, ix, iy);
                case MAP -> drawPin(g, ix, iy);
                case USERS -> drawUsers(g, ix, iy);
            }

            // alert badge on the icon
            if (badge != WeatherAlert.Level.NORMAL) {
                g.setColor(Color.WHITE);
                g.fillOval(ix + 17, iy - 4, 14, 14);
                g.setColor(AlertStyle.color(badge));
                g.fillOval(ix + 19, iy - 2, 10, 10);
            }

            // label fades in with the flyout
            double k = Math.max(0, (openness - 0.35) / 0.65);
            if (k > 0) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) k));
                g.setColor(Color.WHITE);
                g.setFont(new Font("SansSerif", selected ? Font.BOLD : Font.PLAIN, 14));
                g.drawString(label, 58, h / 2 + 5);
                if (badge != WeatherAlert.Level.NORMAL) {
                    String t = badge == WeatherAlert.Level.RED ? "RED" : badge == WeatherAlert.Level.ORANGE ? "ORANGE" : "YELLOW";
                    g.setFont(new Font("SansSerif", Font.BOLD, 10));
                    int tw = g.getFontMetrics().stringWidth(t) + 14;
                    g.setColor(AlertStyle.color(badge));
                    g.fill(new RoundRectangle2D.Float(w - tw - 12, h / 2f - 10, tw, 20, 12, 12));
                    g.setColor(AlertStyle.onColor(badge));
                    g.drawString(t, w - tw - 5, h / 2 + 4);
                }
            }
            g.dispose();
        }

        private void drawHome(Graphics2D g, int x, int y) {
            Path2D p = new Path2D.Double();
            p.moveTo(x + 2, y + 12);
            p.lineTo(x + 12, y + 3);
            p.lineTo(x + 22, y + 12);
            g.draw(p);
            Path2D b = new Path2D.Double();
            b.moveTo(x + 5, y + 10);
            b.lineTo(x + 5, y + 21);
            b.lineTo(x + 10, y + 21);
            b.lineTo(x + 10, y + 14);
            b.lineTo(x + 14, y + 14);
            b.lineTo(x + 14, y + 21);
            b.lineTo(x + 19, y + 21);
            b.lineTo(x + 19, y + 10);
            g.draw(b);
        }

        private void drawCloud(Graphics2D g, int x, int y) {
            g.setColor(new Color(253, 224, 71));
            g.fill(new Ellipse2D.Double(x + 12, y - 1, 11, 11));
            g.setColor(Color.WHITE);
            Area a = new Area();
            a.add(new Area(new Ellipse2D.Double(x + 1, y + 9, 11, 11)));
            a.add(new Area(new Ellipse2D.Double(x + 6, y + 5, 12, 12)));
            a.add(new Area(new Ellipse2D.Double(x + 13, y + 10, 10, 10)));
            a.add(new Area(new RoundRectangle2D.Double(x + 5, y + 12, 14, 8, 8, 8)));
            g.fill(a);
        }

        private void drawUsers(Graphics2D g, int x, int y) {
            // front person
            g.draw(new Ellipse2D.Double(x + 3, y + 3, 9, 9));
            Path2D body = new Path2D.Double();
            body.moveTo(x + 1, y + 21);
            body.curveTo(x + 1, y + 14, x + 4, y + 14, x + 7.5, y + 14);
            body.curveTo(x + 11, y + 14, x + 14, y + 14, x + 14, y + 21);
            g.draw(body);
            // back person
            Path2D head = new Path2D.Double();
            head.moveTo(x + 14, y + 3.5);
            head.curveTo(x + 19, y + 2, x + 22, y + 7, x + 18, y + 10.5);
            g.draw(head);
            Path2D b2 = new Path2D.Double();
            b2.moveTo(x + 17, y + 14.5);
            b2.curveTo(x + 21, y + 14.5, x + 23, y + 16, x + 23, y + 21);
            g.draw(b2);
        }

        private void drawPin(Graphics2D g, int x, int y) {
            Path2D p = new Path2D.Double();
            p.moveTo(x + 12, y + 23);
            p.curveTo(x + 3, y + 14, x + 3, y + 11, x + 3, y + 9);
            p.curveTo(x + 3, y + 3, x + 8, y + 0, x + 12, y + 0);
            p.curveTo(x + 16, y + 0, x + 21, y + 3, x + 21, y + 9);
            p.curveTo(x + 21, y + 11, x + 21, y + 14, x + 12, y + 23);
            g.draw(p);
            g.fill(new Ellipse2D.Double(x + 8.5, y + 5.5, 7, 7));
        }
    }

    /** Small "signed in as" card at the bottom. */
    /** "Log out" row: power icon always, label fades in as the flyout opens. */
    private class LogoutItem extends JComponent {
        private boolean hover;

        LogoutItem(Runnable onLogout) {
            setPreferredSize(new Dimension(10, 44));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Log out");
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { if (onLogout != null) onLogout.run(); }
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g.setColor(new Color(255, 255, 255, hover ? 70 : 30));
            g.fill(new RoundRectangle2D.Float(0, 0, w, h, 18, 18));
            // power icon
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int cx = 25, cy = h / 2;
            g.draw(new Arc2D.Double(cx - 8, cy - 7, 16, 16, 120, 300, Arc2D.OPEN));
            g.draw(new Line2D.Double(cx, cy - 10, cx, cy - 1));
            double k = Math.max(0, (openness - 0.45) / 0.55);
            if (k > 0) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) k));
                g.setFont(new Font("SansSerif", Font.BOLD, 13));
                g.drawString("Log out", 52, cy + 5);
            }
            g.dispose();
        }
    }

    private class UserChip extends JComponent {
        private final String name, role;

        UserChip(String name, String role) {
            this.name = name == null ? "Guest" : name;
            this.role = role == null ? "" : role;
            setPreferredSize(new Dimension(10, 54));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g.setColor(new Color(255, 255, 255, 36));
            g.fill(new RoundRectangle2D.Float(0, 4, w, h - 4, 18, 18));
            g.setColor(new Color(255, 255, 255, 60));
            g.fillOval(8, 12, 34, 34);
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 15));
            String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
            g.drawString(initial, 25 - g.getFontMetrics().stringWidth(initial) / 2, 35);

            double k = Math.max(0, (openness - 0.45) / 0.55);
            if (k > 0) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) k));
                g.setFont(new Font("SansSerif", Font.BOLD, 13));
                g.drawString(name, 52, 28);
                g.setFont(new Font("SansSerif", Font.PLAIN, 11));
                g.setColor(new Color(255, 255, 255, 200));
                g.drawString(role, 52, 43);
            }
            g.dispose();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        // transparent: only the rounded gradient body is visible
    }
}
