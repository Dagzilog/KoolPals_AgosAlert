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

// eto yung for sakes na di na mag sesetup si jerico nung viewer ng sqlite pag inopen mo yung link sa terminal lalabas yung table nung accs natin
public class UserWebServer {
    private final HttpServer server;
    private final UserRepository userRepository;

    public UserWebServer(UserRepository userRepository, int port) throws IOException {
        this.userRepository = userRepository;
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        this.server.createContext("/users", new UserTableHandler());
        this.server.setExecutor(null);
    }

    public void start() {
        server.start();
        System.out.println("Local Web Table Viewer started at http://localhost:8080/users");
    }

    private class UserTableHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            List<User> users = userRepository.getAllUsers();

            StringBuilder html = new StringBuilder();
            html.append("<!DOCTYPE html><html><head><title>AgosAlert - Local Database</title>");
            html.append("<style>body{font-family:Arial;margin:40px;background:#f4f7f6;}");
            html.append("table{border-collapse:collapse;width:60%;background:white;box-shadow:0 2px 5px rgba(0,0,0,0.1);}");
            html.append("th,td{border:1px solid #ddd;padding:12px;text-align:left;}");
            html.append("th{background-color:#2c3e50;color:white;}</style></head><body>");
            html.append("<h2>Local SQLite Database Users & Roles</h2>");
            html.append("<table><tr><th>ID</th><th>Username</th><th>Password</th><th>Role</th></tr>");

            for (User u : users) {
                html.append("<tr><td>").append(u.getId())
                    .append("</td><td>").append(u.getUsername())
                    .append("</td><td>").append(u.getPassword())
                    .append("</td><td><strong>").append(u.getRole())
                    .append("</strong></td></tr>");
            }
            html.append("</table></body></html>");

            byte[] bytes = html.toString().getBytes("UTF-8");
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, bytes.length);
            OutputStream os = exchange.getResponseBody();
            os.write(bytes);
            os.close();
        }
    }
}