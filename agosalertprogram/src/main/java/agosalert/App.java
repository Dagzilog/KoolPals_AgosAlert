package agosalert;

import agosalert.repository.DatabaseConnector;
import agosalert.repository.SqlDatabaseConnector;
import agosalert.repository.UserRepository;
import agosalert.repository.WeatherRepository;
import agosalert.service.AuthService;
import agosalert.service.WeatherService;
import agosalert.ui.DashboardFrame;
import agosalert.ui.LoginDialog;
import agosalert.web.UserWebServer;

import javax.swing.*;

public class App {
    public static void main(String[] args) {
        // 1. Initialize local database and services
        DatabaseConnector dbConnector = new SqlDatabaseConnector();
        UserRepository userRepository = new UserRepository(dbConnector);
        AuthService authService = new AuthService(userRepository);
        WeatherRepository repository = new WeatherRepository();
        WeatherService service = new WeatherService(repository);

        // 2. Start local web inspector for checking SQLite table via browser
        try {
            UserWebServer webServer = new UserWebServer(userRepository, 8080);
            webServer.start();
        } catch (Exception e) {
            System.out.println("Web server startup note: " + e.getMessage());
        }

        // 3. Launch Swing Login / Register Dialog
        SwingUtilities.invokeLater(() -> {
            LoginDialog loginDlg = new LoginDialog(null, authService);
            loginDlg.setVisible(true);

            if (loginDlg.isSucceeded()) {
                DashboardFrame dashboard = new DashboardFrame(service); 
                dashboard.setVisible(true);
                JOptionPane.showMessageDialog(null, 
                    "Welcome to your Weather Dashboard Application!", 
                    "AgosAlert", JOptionPane.INFORMATION_MESSAGE);
            } else {
                System.exit(0);
            }
        });
    }
}