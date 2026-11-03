package agosalert.web;


import agosalert.model.User;
import agosalert.repository.UserRepository;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.List;

public class UserWebServer {
    private final UserRepository userRepository;
    private HttpServer server;

    public UserWebServer(UserRepository userRepository, int port) throws IOException {
        this.userRepository = userRepository;
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        this.server.createContext("/users", new UserTableHandler());
        this.server.setExecutor(null);
    }

    public void start() {
        server.start();
        System.out.println("Web server started at http://localhost:8080/users");
    }

    private class UserTableHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            List<User> users = userRepository.getAllUsers();

            StringBuilder html = new StringBuilder();
            html.append("<!DOCTYPE html><html><head><title>AgosAlert - User Database</title>");
            html.append("<style>body{font-family:Arial;margin:40px;}");
            html.append("table{border-collapse:collapse;width:50%;}");
            html.append("th,td{border:1px solid #ddd;padding:8px;text-align:left;}");
            html.append("th{background-color:#4CAF50;color:white;}</style></head><body>");
            html.append("<h2>Registered Users Table</h2>");
            html.append("<table><tr><th>ID</th><th>Username</th><th>Password</th></tr>");

            for (User u : users) {
                html.append("<tr><td>").append(u.getId())
                    .append("</td><td>").append(u.getUsername())
                    .append("</td><td>").append(u.getPassword())
                    .append("</td></tr>");
            }
            html.append("</table></body></html>");

            byte[] responseBytes = html.toString().getBytes("UTF-8");
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, responseBytes.length);
            OutputStream os = exchange.getResponseBody();
            os.write(responseBytes);
            os.close();
        }
    }
}