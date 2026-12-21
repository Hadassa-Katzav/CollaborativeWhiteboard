package org.example;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * The DatabaseConnection class is responsible for managing and establishing
 * connections to the MySQL database utilized by the collaborative whiteboard application.
 *
 * <p>It utilizes JDBC (Java Database Connectivity) to connect to a local MySQL instance
 * using predefined credentials and connection parameters.</p>
 *
 * @author Student
 * @version 1.0
 */
public class DatabaseConnection {

    /** The JDBC connection URL for the local MySQL database named 'whiteboard'. */
    private static final String URL = "jdbc:mysql://localhost:3306/whiteboard?useSSL=false&serverTimezone=UTC";

    /** The database username used for authentication. */
    private static final String USER = "root";

    /** The database password used for authentication. */
    private static final String PASSWORD = "";

    /**
     * Establishes and returns a new active connection to the MySQL whiteboard database.
     *
     * <p>If the connection is successful, a confirmation message is printed to the console.
     * If a {@link SQLException} occurs, the error details are printed for debugging purposes.</p>
     *
     * @return a {@link Connection} object representing the database session,
     *         or {@plus null} if the connection attempt fails.
     */
    public static Connection getConnection() {
        Connection connection = null;
        try {
            connection = DriverManager.getConnection(URL, USER, PASSWORD);
            System.out.println("Connection to whiteboard database established successfully!");
        } catch (SQLException e) {
            System.out.println("Connection failed!");
            e.printStackTrace();
        }
        return connection;
    }
}