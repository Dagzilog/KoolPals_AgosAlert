package agosalert.repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

// gumawa na sya ng sarili nyang path and may file name narin syang susundan if ever man na ipupull through natin sa ibang device ex 
// sa laptop ni jerico yeye di naka mutli line
// lahat nung nasa baba self explenatory connection lang yan ng sql tyaka kung nag coconnect ba yung pinupull mong data or pinupush galing sa model
public class SqlDatabaseConnector implements DatabaseConnector {
    private static final String DB_URL = "jdbc:sqlite:agosalert.db";

    public SqlDatabaseConnector() {
        initializeDatabase();
    }

    @Override
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    @Override
    public void closeConnection(Connection connection) {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private void initializeDatabase() {
        String sqlUsersTable = "CREATE TABLE IF NOT EXISTS users (\n"
                + " id INTEGER PRIMARY KEY AUTOINCREMENT,\n"
                + " username TEXT NOT NULL UNIQUE,\n"
                + " password TEXT NOT NULL,\n"
                + " role TEXT NOT NULL DEFAULT 'VIEWER'\n"
                + ");";

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sqlUsersTable);
            
            // Seed default admin account if not already present
            String seedAdmin = "INSERT OR IGNORE INTO users (username, password, role) VALUES ('admin', 'admin123', 'ADMIN');";
            stmt.execute(seedAdmin);

            System.out.println("SQLite database, users table, and default admin account initialized.");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}