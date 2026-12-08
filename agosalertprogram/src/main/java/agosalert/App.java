package agosalert;

import agosalert.model.User;
import agosalert.repository.DatabaseConnector;
import agosalert.repository.ReportRepository;
import agosalert.repository.SqlDatabaseConnector;
import agosalert.repository.UserRepository;
import agosalert.repository.WeatherRepository;
import agosalert.service.AuthService;
import agosalert.service.WeatherService;
import agosalert.ui.AppState;
import agosalert.ui.DashboardFrame;
import agosalert.ui.LoginDialog;
import agosalert.ui.RegisterDialog;
import agosalert.web.UserWebServer;

import javax.swing.*;

public class App {
    private static AuthService authServiceRef;
    private static UserRepository userRepositoryRef;
    private static ReportRepository reportRepositoryRef;

    public static void main(String[] args) {
        DatabaseConnector dbConnector = new SqlDatabaseConnector();
        UserRepository userRepository = new UserRepository(dbConnector);
        ReportRepository reportRepository = new ReportRepository(dbConnector);
        AuthService authService = new AuthService(userRepository);
        authServiceRef = authService;
        userRepositoryRef = userRepository;
        reportRepositoryRef = reportRepository;

        try {
            UserWebServer webServer = new UserWebServer(userRepository, 8080);
            webServer.start();
        } catch (Exception e) {
            System.out.println("Could not start local web viewer: " + e.getMessage());
        }

        SwingUtilities.invokeLater(() -> runAuthFlow(authService, userRepository, reportRepository));
    }

    private static void runAuthFlow(AuthService authService, UserRepository userRepository, ReportRepository reportRepository) {
        boolean authenticated = false;
        User currentUser = null;
        String prefill = null;

        while (!authenticated) {
            LoginDialog loginDlg = new LoginDialog(null, authService, prefill);
            loginDlg.setVisible(true);

            if (loginDlg.getLoggedInUser() != null) {
                currentUser = loginDlg.getLoggedInUser();
                authenticated = true;
            } else if (loginDlg.isOpenRegisterRequested()) {
                RegisterDialog regDlg = new RegisterDialog(null, authService);
                regDlg.setVisible(true);
                prefill = regDlg.isRegisteredSuccessfully() ? regDlg.getRegisteredUsername() : null;
            } else {
                System.out.println("Application closed.");
                System.exit(0);
            }
        }

        final User finalUser = currentUser;
        SwingUtilities.invokeLater(() -> {
            WeatherRepository repository = new WeatherRepository();
            WeatherService service = new WeatherService(repository);
            DashboardFrame dashboard = new DashboardFrame(service, finalUser, userRepository, reportRepository);
            dashboard.setTitle("AgosAlert - Logged in as: " + finalUser.getUsername() + " [" + finalUser.getRole() + "]");
            dashboard.setVisible(true);
            System.out.println("Dashboard launched successfully for " + finalUser.getUsername() + " (" + finalUser.getRole() + ")");
        });
    }

    /** Closes the dashboard and goes back to the sign-in screen. */
    public static void logout(JFrame dashboard) {
        AppState.clearListeners();
        SwingUtilities.invokeLater(() -> runAuthFlow(authServiceRef, userRepositoryRef, reportRepositoryRef));
        dashboard.dispose();
    }
}