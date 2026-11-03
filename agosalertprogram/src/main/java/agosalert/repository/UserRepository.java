package agosalert.repository;

import agosalert.model.User;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// tatawagin mo na yung database connector pati yung model and dito kana mag iinsert or mag lalagay ng value sa datasets mo or sa DB
public class UserRepository {
    private final DatabaseConnector dbConnector;

    public UserRepository(DatabaseConnector dbConnector) {
        this.dbConnector = dbConnector;
    }

    public boolean registerUser(User user) {
        String sql = "INSERT INTO users(username, password, role) VALUES(?, ?, ?)";
        try (Connection conn = dbConnector.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, user.getUsername());
            pstmt.setString(2, user.getPassword());
            pstmt.setString(3, user.getRole());
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("Registration failed: " + e.getMessage());
            return false;
        }
    }

    // double verification syempre if wala neto ket anong isalpak mo gagana lang ngani
    public User authenticateUser(String username, String password, String selectedRole) {
        String sql = "SELECT id, username, password, role FROM users WHERE username = ? AND password = ? AND role = ?";
        try (Connection conn = dbConnector.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            pstmt.setString(2, password);
            pstmt.setString(3, selectedRole);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new User(
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getString("password"),
                        rs.getString("role")
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean deleteUser(String username) {
        // gumawa nako ng pinaka unang admin sa lahat ng admin eto lang yung di pwedeng idelete unless tatangalin mo tong code block nato
        if ("admin".equalsIgnoreCase(username)) {
            return false; 
        }
        String sql = "DELETE FROM users WHERE username = ?";
        try (Connection conn = dbConnector.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            int affectedRows = pstmt.executeUpdate();
            return affectedRows > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<User> getAllUsers() {
        List<User> users = new ArrayList<>();
        String sql = "SELECT id, username, password, role FROM users";
        try (Connection conn = dbConnector.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                users.add(new User(
                    rs.getInt("id"),
                    rs.getString("username"),
                    rs.getString("password"),
                    rs.getString("role")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return users;
    }
}