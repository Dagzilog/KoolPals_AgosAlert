package agosalert;

import agosalert.model.User;
import agosalert.repository.DatabaseConnector;
import agosalert.repository.SqlDatabaseConnector;
import agosalert.repository.UserRepository;
import agosalert.repository.WeatherRepository;
import agosalert.service.AuthService;
import agosalert.service.WeatherService;
import agosalert.ui.DashboardFrame;
import agosalert.ui.LoginDialog;
import agosalert.ui.RegisterDialog;
import agosalert.web.UserWebServer;

import javax.swing.*;

public class App {
    public static void main(String[] args) {
        // inininstatiate lang yung mga parameters ng database
        DatabaseConnector dbConnector = new SqlDatabaseConnector();
        UserRepository userRepository = new UserRepository(dbConnector);
        AuthService authService = new AuthService(userRepository);

        

        //local server to para ma check yung db natin may sarili naring port since local lang naman
        try {
            UserWebServer webServer = new UserWebServer(userRepository, 8080);
            webServer.start();
        } catch (Exception e) {
            System.out.println("Could not start local web viewer: " + e.getMessage());
        }

        //authentication lang ng swing to to check if yung parameters nung swing utility mag papassthrough
        SwingUtilities.invokeLater(() -> runAuthFlow(authService, userRepository));
    }

    private static void runAuthFlow(AuthService authService, UserRepository userRepository) {
        boolean authenticated = false;
        User currentUser = null;

        while (!authenticated) {
            LoginDialog loginDlg = new LoginDialog(null, authService);
            loginDlg.setVisible(true);

            if (loginDlg.getLoggedInUser() != null) {
                currentUser = loginDlg.getLoggedInUser();
                authenticated = true;
            } else if (loginDlg.isOpenRegisterRequested()) {
                RegisterDialog regDlg = new RegisterDialog(null, authService);
                regDlg.setVisible(true);
                // loop if di gumana yung request
            } else {
                System.out.println("Application closed.");
                System.exit(0);
            }
        }

        // This just calls the dashboard itself
        final User finalUser = currentUser;
        SwingUtilities.invokeLater(() -> {
            WeatherRepository repository = new WeatherRepository();
            WeatherService service = new WeatherService(repository);
            DashboardFrame dashboard = new DashboardFrame(service, finalUser, userRepository);
            dashboard.setTitle("AgosAlert - Logged in as: " + finalUser.getUsername() + " [" + finalUser.getRole() + "]");
            dashboard.setVisible(true);
            System.out.println("Dashboard launched successfully for " + finalUser.getUsername() + " (" + finalUser.getRole() + ")");
        });
    }
}