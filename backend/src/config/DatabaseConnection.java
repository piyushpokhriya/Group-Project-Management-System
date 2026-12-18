package config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

// Establishes a JDBC connection with the MySQL database
public class DatabaseConnection {

    private static final String URL =
            "jdbc:mysql://localhost:3306/gpms";

    private static final String USER = "root";
    private static final String PASSWORD =
            System.getenv("GPMS_DB_PASSWORD");

    // Returns a database connection for backend operations
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}