package agosalert.repository;

import java.sql.Connection;
import java.sql.SQLException;

public interface DatabaseConnector {
    Connection getConnection() throws SQLException;
    void closeConnection(Connection connection);
}