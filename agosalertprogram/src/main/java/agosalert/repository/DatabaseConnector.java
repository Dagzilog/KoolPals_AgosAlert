package agosalert.repository;

import java.sql.Connection;
import java.sql.SQLException;

// sariling classs nung database asking connection sa sqlite
public interface DatabaseConnector {
    Connection getConnection() throws SQLException;
    void closeConnection(Connection connection);
}