package org.example;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * The DatabaseManager class is responsible for managing the connection to the MySQL database
 * and initializing the core database schema (tables and relationships).
 *
 * <p>Key responsibilities include:</p>
 * <ul>
 *   <li>Establishing and returning JDBC connections using predefined credentials.</li>
 *   <li>Creating all necessary project tables if they do not already exist (User, Board, DrawingElement, Message, BoardParticipant).</li>
 *   <li>Enforcing referential integrity and foreign key constraints across relational tables.</li>
 * </ul>
 *
 * @author Hadassa Katzav
 * @version 1.0
 */
public class DatabaseManager {
    // Database connection configuration parameters
    private static final String URL = "jdbc:mysql://localhost:3306/whiteboard?useUnicode=true&characterEncoding=UTF-8&useSSL=false&serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASSWORD = "";

    /**
     * Establishes and returns a new connection to the MySQL whiteboard database.
     *
     * @return a JDBC {@link Connection} object, or null if the connection fails
     */
    public static Connection getConnection() {
        Connection conn = null;
        try {
            // Attempt to connect to the database using DriverManager
            conn = DriverManager.getConnection(URL, USER, PASSWORD);
            System.out.println("Connection to whiteboard database established successfully!");
        } catch (SQLException e) {
            System.out.println("Connection failed!");
            e.printStackTrace();
        }
        return conn;
    }

    /**
     * Automatically creates all necessary database tables for the application
     * (User, Board, DrawingElement, Message, and BoardParticipant) with proper
     * primary keys, auto-increment fields, and foreign key constraints.
     */
    public static void createTables() {
        // SQL statement for creating the User table
        String userTable = "CREATE TABLE IF NOT EXISTS User (" +
                "ID INT AUTO_INCREMENT PRIMARY KEY, " +
                "Username VARCHAR(255) UNIQUE NOT NULL, " +
                "Password VARCHAR(255) NOT NULL, " +
                "Email VARCHAR(255) NOT NULL)";

        // SQL statement for creating the Board table with a foreign key referencing User
        String boardTable = "CREATE TABLE IF NOT EXISTS Board (" +
                "ID INT AUTO_INCREMENT PRIMARY KEY, " +
                "BoardName VARCHAR(255) NOT NULL, " +
                "OwnerID INT, " +
                "CreatedAt TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (OwnerID) REFERENCES User(ID))";

        // SQL statement for creating the DrawingElement table for shapes/drawings
        String elementTable = "CREATE TABLE IF NOT EXISTS DrawingElement (" +
                "ID INT AUTO_INCREMENT PRIMARY KEY, " +
                "BoardID INT NOT NULL, " +
                "UserID INT NULL, " +
                "ElementType VARCHAR(50) NOT NULL, " +
                "ElementData TEXT NOT NULL, " +
                "CreatedAt TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (BoardID) REFERENCES Board(ID), " +
                "FOREIGN KEY (UserID) REFERENCES User(ID))";

        // SQL statement for creating the Message table for chat functionality
        String messageTable = "CREATE TABLE IF NOT EXISTS Message (" +
                "ID INT AUTO_INCREMENT PRIMARY KEY, " +
                "BoardID INT, " +
                "UserID INT, " +
                "Content TEXT, " +
                "Timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (BoardID) REFERENCES Board(ID), " +
                "FOREIGN KEY (UserID) REFERENCES User(ID))";

        // SQL statement for creating the BoardParticipant table to track unique board participants
        String participantTable = "CREATE TABLE IF NOT EXISTS BoardParticipant (" +
                "BoardID INT NOT NULL, " +
                "UserID INT NOT NULL, " +
                "JoinedAt TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "PRIMARY KEY (BoardID, UserID), " +
                "FOREIGN KEY (BoardID) REFERENCES Board(ID), " +
                "FOREIGN KEY (UserID) REFERENCES User(ID))";

        // Execute table creation scripts sequentially using a try-with-resources block
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute(userTable);
            stmt.execute(boardTable);
            stmt.execute(elementTable);
            stmt.execute(messageTable);
            stmt.execute(participantTable);

            System.out.println("All project tables created successfully according to the design document!");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}