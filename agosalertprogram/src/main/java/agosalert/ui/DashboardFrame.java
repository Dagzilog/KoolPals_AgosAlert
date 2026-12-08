package agosalert.ui;

import agosalert.model.User;
import agosalert.repository.ReportRepository;
import agosalert.repository.UserRepository;
import agosalert.service.WeatherService;

import javax.swing.*;
import java.awt.*;

public class DashboardFrame extends JFrame {

    private final User currentUser;
    private final UserRepository userRepository;
    private final ReportRepository reportRepository;

    public DashboardFrame(WeatherService weatherService, User currentUser, UserRepository userRepository) {
        this(weatherService, currentUser, userRepository, null);
    }

    public DashboardFrame(WeatherService weatherService, User currentUser,
                          UserRepository userRepository, ReportRepository reportRepository) {
        this.currentUser = currentUser;
        this.userRepository = userRepository;
        this.reportRepository = reportRepository;

        setTitle("AgosAlert Weather Dashboard — " + (currentUser != null ? currentUser.getUsername() : "Guest"));
        setSize(1140, 780);
        setMinimumSize(new Dimension(1000, 720));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        setContentPane(new AppShell(weatherService, userRepository, reportRepository,
                currentUser != null ? currentUser.getUsername() : "Guest",
                currentUser != null ? currentUser.getRole() : "",
                this::logout));
    }

    private void logout() {
        if (LogoutDialog.confirm(this, currentUser != null ? currentUser.getUsername() : "")) {
            agosalert.App.logout(this);
        }
    }
}