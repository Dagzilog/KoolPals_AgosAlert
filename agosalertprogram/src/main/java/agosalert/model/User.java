package agosalert.model;

// for user modeling meaning eto dapat yung structure ng isang user 
public class User {
    private int id;
    private String username;
    private String password;
    private String role; // "ADMIN" or "VIEWER"

    public User(int id, String username, String password, String role) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.role = role;
    }

    public User(String username, String password, String role) {
        this.username = username;
        this.password = password;
        this.role = role;
    }

    public int getId() { return id; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getRole() { return role; }
}