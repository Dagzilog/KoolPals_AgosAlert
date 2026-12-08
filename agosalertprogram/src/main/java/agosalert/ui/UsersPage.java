package agosalert.ui;

import agosalert.model.User;
import agosalert.repository.UserRepository;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * Admin-only page: "Registered User Management". Glass table of every account with a Refresh button
 * and a Delete Selected Account button. Replaces the old AdminAccountsDialog + top menu bar.
 */
public class UsersPage extends JPanel {

    private static final Color PAGE_BG = new Color(224, 242, 254);
    private static final Color WHITE_SOFT = new Color(255, 255, 255, 215);

    private final UserRepository userRepository;
    private final String currentUsername;

    private final GradientPanel card = new GradientPanel();
    private final JLabel countLabel = UiKit.label(" ", Font.PLAIN, 12, WHITE_SOFT);
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"ID", "Username", "Password", "Role"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public UsersPage(UserRepository userRepository, String currentUsername) {
        super(new BorderLayout());
        this.userRepository = userRepository;
        this.currentUsername = currentUsername;
        setBackground(PAGE_BG);
        setBorder(new EmptyBorder(18, 18, 18, 18));

        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(20, 22, 18, 22));
        card.add(buildHeader(), BorderLayout.NORTH);
        card.add(buildTable(), BorderLayout.CENTER);
        card.add(buildFooter(), BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);

        AppState.addListener((d, theme, alerts) -> card.setTheme(theme), true);
        loadUsers();
    }

    // ------------------------------------------------------------------ layout

    private JComponent buildHeader() {
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(UiKit.left(UiKit.label("Registered User Management", Font.BOLD, 19, Color.WHITE)));
        left.add(Box.createVerticalStrut(2));
        left.add(UiKit.left(countLabel));

        GlassButton refresh = new GlassButton("Refresh");
        refresh.setPreferredSize(new Dimension(110, 38));
        refresh.addActionListener(e -> loadUsers());

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false);
        right.add(refresh);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JComponent buildTable() {
        table.setOpaque(false);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setRowHeight(42);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFocusable(false);
        table.setDefaultRenderer(Object.class, new CellRenderer());
        table.getColumnModel().getColumn(3).setCellRenderer(new RoleRenderer());
        table.getColumnModel().getColumn(0).setPreferredWidth(60);
        table.getColumnModel().getColumn(0).setMaxWidth(90);
        table.getColumnModel().getColumn(1).setPreferredWidth(300);
        table.getColumnModel().getColumn(2).setPreferredWidth(300);
        table.getColumnModel().getColumn(3).setPreferredWidth(110);

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setResizingAllowed(false);
        header.setOpaque(false);
        header.setDefaultRenderer(new HeaderRenderer());
        header.setPreferredSize(new Dimension(10, 38));

        JScrollPane sp = UiKit.scroll(table);
        if (sp.getColumnHeader() != null) {
            sp.getColumnHeader().setOpaque(false);
        }
        sp.getViewport().setOpaque(false);

        JPanel glass = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(255, 255, 255, 38));
                g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 22, 22));
                g.setColor(new Color(255, 255, 255, 90));
                g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 22, 22));
                g.dispose();
            }
        };
        glass.setOpaque(false);
        glass.setBorder(new EmptyBorder(6, 8, 8, 8));
        glass.add(sp, BorderLayout.CENTER);
        return glass;
    }

    private JComponent buildFooter() {
        DangerButton delete = new DangerButton("Delete Selected Account");
        delete.setPreferredSize(new Dimension(210, 40));
        delete.addActionListener(e -> deleteSelected());

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(delete);
        return footer;
    }

    // ------------------------------------------------------------------ data
    public void refreshUsers() {
        loadUsers();
    }
    private void loadUsers() {
        model.setRowCount(0);
        if (userRepository == null) {
            countLabel.setText("0 registered accounts (no repository)");
            return;
        }
        try {
            List<User> users = userRepository.getAllUsers();
            if (users != null) {
                for (User u : users) {
                    model.addRow(new Object[]{u.getId(), u.getUsername(), u.getPassword(), u.getRole()});
                }
            }
            int size = users == null ? 0 : users.size();
            countLabel.setText(size + (size == 1 ? " registered account" : " registered accounts"));
        } catch (Exception ex) {
            ex.printStackTrace();
            countLabel.setText("Unable to load accounts");
        }
    }

    private void deleteSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            notice("Select an account", "Click a user in the table first, then press delete.");
            return;
        }
        String target = (String) model.getValueAt(row, 1);

        if ("admin".equalsIgnoreCase(target)) {
            notice("Not allowed", "The primary system administrator account cannot be deleted.");
            return;
        }
        if (target.equalsIgnoreCase(currentUsername)) {
            notice("Not allowed", "You can't delete the account you are signed in with.");
            return;
        }
        if (!confirm("Delete account?", "\"" + target + "\" will be permanently removed.")) return;

        if (userRepository.deleteUser(target)) {
            loadUsers();
        } else {
            notice("Delete failed", "Something went wrong while deleting " + target + ".");
        }
    }

    private Frame owner() { return (Frame) SwingUtilities.getWindowAncestor(this); }

    private void notice(String title, String message) { new Msg(owner(), title, message, false).setVisible(true); }

    private boolean confirm(String title, String message) {
        Msg m = new Msg(owner(), title, message, true);
        m.setVisible(true);
        return m.ok;
    }

    // ------------------------------------------------------------------ pieces

    /** Small glass message / confirmation dialog in the same style as the Log out dialog. */
    private static class Msg extends AuthKit.GlassDialog {
        boolean ok;

        Msg(Frame parent, String title, String message, boolean confirm) {
            super(parent, "AgosAlert — " + title, 380, 330);
            addBrand();
            addHeading(title, message);
            content.add(Box.createVerticalGlue());
            if (confirm) {
                GlassButton yes = new GlassButton("Delete");
                GlassButton no = new GlassButton("Cancel");
                yes.addActionListener(e -> { ok = true; dispose(); });
                no.addActionListener(e -> dispose());
                content.add(AuthKit.buttonRow(yes, no));
                getRootPane().setDefaultButton(no);
            } else {
                GlassButton close = new GlassButton("OK");
                close.addActionListener(e -> dispose());
                close.setPreferredSize(new Dimension(120, 40));
                JPanel one = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
                one.setOpaque(false);
                one.setAlignmentX(Component.LEFT_ALIGNMENT);
                one.add(close);
                content.add(one);
                getRootPane().setDefaultButton(close);
            }
            setLocationRelativeTo(parent);
        }
    }

    /** Soft red "Delete Selected Account" button. */
    private static class DangerButton extends JButton {
        DangerButton(String text) {
            super(text);
            setFont(new Font("SansSerif", Font.BOLD, 13));
            setForeground(Color.WHITE);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int a = getModel().isPressed() ? 235 : getModel().isRollover() ? 215 : 190;
            g.setColor(new Color(203, 109, 124, a));
            g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
            g.setColor(new Color(255, 255, 255, 110));
            g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 20, 20));
            g.dispose();
            super.paintComponent(g0);
        }
    }

   private static class HeaderRenderer extends DefaultTableCellRenderer {
        HeaderRenderer() {
            setOpaque(true);
            setBackground(new Color(235, 240, 248));
        }

        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            super.getTableCellRendererComponent(t, v, false, false, r, c);
            setText(v == null ? "" : v.toString().toUpperCase());
            setFont(new Font("SansSerif", Font.BOLD, 11));
            setForeground(new Color(30, 41, 59));
            setBackground(new Color(235, 240, 248));
            setBorder(new EmptyBorder(0, 14, 0, 8));
            return this;
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            g.setColor(new Color(148, 163, 184, 140));
            g.fillRect(0, getHeight() - 1, getWidth(), 1);
        }
    }

    /** Transparent cell with zebra stripe + selection highlight. */
    private static class CellRenderer extends DefaultTableCellRenderer {
        private int bgAlpha;

        CellRenderer() { setOpaque(false); }

        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int row, int col) {
            super.getTableCellRendererComponent(t, v, false, false, row, col);
            setForeground(Color.WHITE);
            setFont(new Font("SansSerif", col == 1 ? Font.BOLD : Font.PLAIN, 13));
            setBorder(new EmptyBorder(0, 14, 0, 8));
            bgAlpha = sel ? 85 : (row % 2 == 1 ? 30 : 0);
            return this;
        }

        @Override protected void paintComponent(Graphics g0) {
            paintStripe(g0, this, bgAlpha);
            super.paintComponent(g0);
        }
    }

    /** ADMIN = yellow pill, VIEWER = frosted pill. */
    private static class RoleRenderer extends DefaultTableCellRenderer {
        private int bgAlpha;
        private boolean admin;
        private String role = "";

        RoleRenderer() { setOpaque(false); }

        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int row, int col) {
            super.getTableCellRendererComponent(t, "", false, false, row, col);
            role = v == null ? "" : v.toString().toUpperCase();
            admin = "ADMIN".equals(role);
            bgAlpha = sel ? 85 : (row % 2 == 1 ? 30 : 0);
            return this;
        }

        @Override protected void paintComponent(Graphics g0) {
            paintStripe(g0, this, bgAlpha);
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(new Font("SansSerif", Font.BOLD, 10));
            FontMetrics fm = g.getFontMetrics();
            int w = fm.stringWidth(role) + 26, h = 22;
            int x = 6, y = (getHeight() - h) / 2;
            if (admin) {
                g.setColor(new Color(250, 214, 60));
                g.fill(new RoundRectangle2D.Float(x, y, w, h, h, h));
                g.setColor(new Color(66, 32, 6));
            } else {
                g.setColor(new Color(255, 255, 255, 70));
                g.fill(new RoundRectangle2D.Float(x, y, w, h, h, h));
                g.setColor(new Color(255, 255, 255, 140));
                g.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, w - 1, h - 1, h, h));
                g.setColor(Color.WHITE);
            }
            g.drawString(role, x + 13, y + (h + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }

    private static void paintStripe(Graphics g0, JComponent c, int alpha) {
        if (alpha <= 0) return;
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(255, 255, 255, alpha));
        g.fillRect(0, 0, c.getWidth(), c.getHeight());
        g.dispose();
    }
}
