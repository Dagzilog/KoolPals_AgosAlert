package agosalert.ui;

import agosalert.repository.ReportRepository;
import agosalert.repository.UserRepository;
import agosalert.service.WeatherService;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class AppShell extends JLayeredPane {

    private static final Color PAGE_BG = new Color(224, 242, 254);

    private final JPanel pages = new JPanel(new CardLayout());
    private final Scrim scrim = new Scrim();
    private final FlyoutMenu flyout;
    private final DashboardPanel home;
    private JComponent weatherPage, mapPage, usersPage;
    private final WeatherService service;
    private final UserRepository userRepository;
    private final ReportRepository reportRepository;
    private final String username;
    private final boolean isAdmin;

    public AppShell(WeatherService service, UserRepository userRepository,
                    String username, String role, Runnable onLogout) {
        this(service, userRepository, null, username, role, onLogout);
    }

    public AppShell(WeatherService service, UserRepository userRepository, ReportRepository reportRepository,
                    String username, String role, Runnable onLogout) {
        this.service = service;
        this.userRepository = userRepository;
        this.reportRepository = reportRepository;
        this.username = username;
        this.isAdmin = "ADMIN".equalsIgnoreCase(role);
        setOpaque(true);
        setBackground(PAGE_BG);

        home = new DashboardPanel(service);
        pages.add(home, "home");

        flyout = new FlyoutMenu(username, role, isAdmin, this::show, this::doLayout, onLogout);

        add(pages, DEFAULT_LAYER);
        add(scrim, PALETTE_LAYER);
        add(flyout, MODAL_LAYER);

        scrim.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { flyout.setOpen(false); }
        });
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "closeFlyout");
        getActionMap().put("closeFlyout", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { flyout.setOpen(false); }
        });
    }

    private void show(FlyoutMenu.Page p) {
        if (p == FlyoutMenu.Page.WEATHER) {
            if (weatherPage == null) {
                weatherPage = new WeatherPage(service, reportRepository, isAdmin, username);
                pages.add(weatherPage, "weather");
            } else {
                ((WeatherPage) weatherPage).refreshSelectedDay();
            }
        }
        if (p == FlyoutMenu.Page.MAP && mapPage == null) {
            mapPage = new MapPage();
            pages.add(mapPage, "map");
        }
        if (p == FlyoutMenu.Page.USERS) {
            if (usersPage == null) {
                usersPage = new UsersPage(userRepository, username);
                pages.add(usersPage, "users");
            } else {
                ((UsersPage) usersPage).refreshUsers();
            }
        }
        ((CardLayout) pages.getLayout()).show(pages, p.name().toLowerCase());
        pages.revalidate();
        pages.repaint();
    }

    @Override
    public void doLayout() {
        int w = getWidth(), h = getHeight();
        int rail = FlyoutMenu.RAIL_W;
        pages.setBounds(rail, 0, Math.max(0, w - rail), h);
        scrim.setBounds(0, 0, w, h);
        scrim.setVisible(flyout.openness() > 0.01);
        flyout.setBounds(0, 0, flyout.currentWidth(), h);
        flyout.validate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        g.setColor(PAGE_BG);
        g.fillRect(0, 0, getWidth(), getHeight());
    }

    private class Scrim extends JComponent {
        Scrim() { setVisible(false); }

        @Override
        protected void paintComponent(Graphics g) {
            int a = (int) (70 * flyout.openness());
            g.setColor(new Color(15, 23, 42, a));
            g.fillRect(0, 0, getWidth(), getHeight());
        }
    }
}