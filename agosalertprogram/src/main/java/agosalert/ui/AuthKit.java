package agosalert.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Shared look for the Login / Create Account / Log out windows:
 * dark-navy -> indigo gradient card, glass inputs, role toggle and glass buttons.
 */
final class AuthKit {
    private AuthKit() {}

    static final int CARD_ARC = 28;
    static final Color TEXT = Color.WHITE;
    static final Color MUTED = new Color(255, 255, 255, 205);
    static final Color ERROR = new Color(254, 202, 202);
    static final Color OK = new Color(187, 247, 208);

    /** Frameless, rounded, draggable modal dialog with the AgosAlert night-sky gradient. */
    abstract static class GlassDialog extends JDialog {
        protected final JPanel content = new JPanel();
        private Point dragStart;

        GlassDialog(Frame parent, String title, int width, int height) {
            super(parent, title, true);
            setUndecorated(true);
            setResizable(false);

            Backdrop root = new Backdrop();
            root.setLayout(new BorderLayout());
            setContentPane(root);

            content.setOpaque(false);
            content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
            content.setBorder(new EmptyBorder(26, 34, 26, 34));
            root.add(content, BorderLayout.CENTER);
            root.add(closeBar(), BorderLayout.NORTH);

            // drag the window by its background
            MouseAdapter drag = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) { dragStart = e.getPoint(); }
                @Override public void mouseDragged(MouseEvent e) {
                    if (dragStart == null) return;
                    Point p = getLocation();
                    setLocation(p.x + e.getX() - dragStart.x, p.y + e.getY() - dragStart.y);
                }
            };
            root.addMouseListener(drag);
            root.addMouseMotionListener(drag);

            // ESC closes
            root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "close");
            root.getActionMap().put("close", new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) { dispose(); }
            });

            setSize(width, height);
            setShape(new RoundRectangle2D.Float(0, 0, width, height, CARD_ARC, CARD_ARC));
        }

        private JComponent closeBar() {
            JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            bar.setOpaque(false);
            bar.setBorder(new EmptyBorder(10, 0, 0, 14));
            JButton x = new JButton("✕");
            x.setFont(new Font("SansSerif", Font.PLAIN, 14));
            x.setForeground(new Color(255, 255, 255, 190));
            x.setContentAreaFilled(false);
            x.setBorderPainted(false);
            x.setFocusPainted(false);
            x.setFocusable(false);
            x.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            x.setToolTipText("Close");
            x.addActionListener(e -> dispose());
            bar.add(x);
            return bar;
        }

        /** Logo + "AgosAlert" + tagline, centered. */
        protected void addBrand() {
            content.add(new Brand());
            content.add(Box.createVerticalStrut(16));
        }

        protected void addHeading(String title, String subtitle) {
            JLabel t = label(title, Font.BOLD, 22, TEXT);
            JLabel s = label(subtitle, Font.PLAIN, 12, MUTED);
            for (JLabel l : new JLabel[]{t, s}) {          // full-width, text centered
                l.setAlignmentX(Component.LEFT_ALIGNMENT);
                l.setHorizontalAlignment(SwingConstants.CENTER);
                l.setMaximumSize(new Dimension(Integer.MAX_VALUE, l.getPreferredSize().height));
            }
            content.add(t);
            content.add(Box.createVerticalStrut(3));
            content.add(s);
            content.add(Box.createVerticalStrut(16));
        }

        protected void addField(String caption, JComponent field) {
            JLabel l = label(caption.toUpperCase(), Font.BOLD, 10, MUTED);
            l.setAlignmentX(Component.LEFT_ALIGNMENT);
            l.setBorder(new EmptyBorder(0, 2, 4, 0));
            field.setAlignmentX(Component.LEFT_ALIGNMENT);
            content.add(l);
            content.add(field);
            content.add(Box.createVerticalStrut(10));
        }
    }

    /** Night-sky card: top -> mid -> bottom gradient with a soft glow in the top-right corner. */
    static class Backdrop extends JPanel {
        Backdrop() { setOpaque(false); }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            WeatherTheme th = WeatherTheme.CLEAR_NIGHT;
            g.setClip(new RoundRectangle2D.Float(0, 0, w, h, CARD_ARC, CARD_ARC));
            g.setPaint(new LinearGradientPaint(0, 0, 0, h, new float[]{0f, 0.5f, 1f},
                    new Color[]{th.top, th.mid, th.bottom}));
            g.fillRect(0, 0, w, h);
            g.setPaint(new RadialGradientPaint(w * 0.85f, h * 0.04f, Math.max(w, h) * 0.6f,
                    new float[]{0f, 1f},
                    new Color[]{new Color(255, 255, 255, 60), new Color(255, 255, 255, 0)}));
            g.fillRect(0, 0, w, h);
            g.setPaint(new Color(255, 255, 255, 40));
            g.setStroke(new BasicStroke(1.2f));
            g.setClip(null);
            g.draw(new RoundRectangle2D.Float(0.6f, 0.6f, w - 1.2f, h - 1.2f, CARD_ARC, CARD_ARC));
            g.dispose();
        }
    }

    /** Partly-cloudy icon + app name + tagline. */
    static class Brand extends JComponent {
        Brand() {
            setPreferredSize(new Dimension(300, 56));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
            setAlignmentX(Component.LEFT_ALIGNMENT);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Font name = new Font("SansSerif", Font.BOLD, 26);
            Font tag = new Font("SansSerif", Font.PLAIN, 11);
            int icon = 56, gap = 8;
            int nameW = g.getFontMetrics(name).stringWidth("AgosAlert");
            int tagW = g.getFontMetrics(tag).stringWidth("Weather & flood watch");
            int textW = Math.max(nameW, tagW);
            int x0 = (getWidth() - (icon + gap + textW)) / 2;
            WeatherIcon.paint(g, 2, true, x0, 0, icon);
            g.setColor(Color.WHITE);
            g.setFont(name);
            g.drawString("AgosAlert", x0 + icon + gap, 30);
            g.setColor(new Color(255, 255, 255, 200));
            g.setFont(tag);
            g.drawString("Weather & flood watch", x0 + icon + gap, 46);
            g.dispose();
        }
    }

    static JLabel label(String text, int style, int size, Color c) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", style, size));
        l.setForeground(c);
        return l;
    }

    /** Rounded, translucent input wrapper around a (transparent) text component. */
    static class GlassField extends JPanel {
        private boolean focused;

        GlassField(javax.swing.text.JTextComponent field, JComponent trailing) {
            super(new BorderLayout());
            setOpaque(false);
            setBorder(new EmptyBorder(0, 14, 0, 10));
            setPreferredSize(new Dimension(100, 44));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

            style(field);
            add(field, BorderLayout.CENTER);
            if (trailing != null) add(trailing, BorderLayout.EAST);

            field.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { focused = true; repaint(); }
                @Override public void focusLost(FocusEvent e) { focused = false; repaint(); }
            });
            // clicking anywhere on the pill focuses the field
            addMouseListener(new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) { field.requestFocusInWindow(); }
            });
        }

        private static void style(javax.swing.text.JTextComponent c) {
            c.setOpaque(false);
            c.setBorder(BorderFactory.createEmptyBorder());
            c.setFont(new Font("SansSerif", Font.PLAIN, 14));
            c.setForeground(Color.WHITE);
            c.setCaretColor(Color.WHITE);
            c.setSelectionColor(new Color(255, 255, 255, 90));
            c.setSelectedTextColor(Color.WHITE);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            RoundRectangle2D r = new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 18, 18);
            g.setColor(new Color(255, 255, 255, focused ? 62 : 44));
            g.fill(r);
            g.setColor(new Color(255, 255, 255, focused ? 235 : 150));
            g.setStroke(new BasicStroke(focused ? 1.6f : 1f));
            g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 18, 18));
            g.dispose();
            super.paintComponent(g0);
        }
    }

    static GlassField field(javax.swing.text.JTextComponent c) {
        return new GlassField(c, null);
    }

    /** Password input with a Show / Hide toggle on the right. */
    static GlassField passwordField(JPasswordField pf) {
        char echo = pf.getEchoChar();
        JButton eye = new JButton("Show");
        eye.setFont(new Font("SansSerif", Font.BOLD, 11));
        eye.setForeground(new Color(255, 255, 255, 210));
        eye.setContentAreaFilled(false);
        eye.setBorderPainted(false);
        eye.setFocusPainted(false);
        eye.setFocusable(false);
        eye.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        eye.addActionListener(e -> {
            boolean hidden = pf.getEchoChar() != 0;
            pf.setEchoChar(hidden ? (char) 0 : echo);
            eye.setText(hidden ? "Hide" : "Show");
        });
        return new GlassField(pf, eye);
    }

    /** VIEWER | ADMIN segmented choice built from GlassButtons. */
    static class RoleToggle extends JPanel {
        private final GlassButton viewer = new GlassButton("VIEWER");
        private final GlassButton admin = new GlassButton("ADMIN");
        private String selected = "VIEWER";

        RoleToggle() {
            super(new GridLayout(1, 2, 12, 0));
            setOpaque(false);
            setPreferredSize(new Dimension(100, 42));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            viewer.addActionListener(e -> select("VIEWER"));
            admin.addActionListener(e -> select("ADMIN"));
            add(viewer);
            add(admin);
            select("VIEWER");
        }

        void select(String role) {
            selected = role;
            viewer.setSelectedLook("VIEWER".equals(role));
            admin.setSelectedLook("ADMIN".equals(role));
        }

        String getRole() { return selected; }
    }

    /** Two equal glass buttons side by side. */
    static JPanel buttonRow(GlassButton left, GlassButton right) {
        JPanel row = new JPanel(new GridLayout(1, 2, 12, 0));
        row.setOpaque(false);
        row.setPreferredSize(new Dimension(100, 44));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(left);
        row.add(right);
        return row;
    }

    /** One-line status text under the form (errors / success). */
    static JLabel statusLabel() {
        JLabel l = label(" ", Font.PLAIN, 12, ERROR);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        l.setPreferredSize(new Dimension(100, 18));
        l.setHorizontalAlignment(SwingConstants.CENTER);
        l.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
        return l;
    }

    static void showStatus(JLabel l, String text, boolean ok) {
        l.setForeground(ok ? OK : ERROR);
        l.setText(text);
    }
}
