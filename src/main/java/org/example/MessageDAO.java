package org.example;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * The MessageDAO class handles all database operations and persistence logic
 * related to chat messages exchanged within whiteboard sessions.
 *
 * <p>Key functionalities include:</p>
 * <ul>
 *   <li>Inserting new chat messages into the database with proper foreign key bindings.</li>
 *   <li>Retrieving all historical messages for a specific board using a JOIN query
 *       to combine message data with author usernames.</li>
 * </ul>
 *
 * @author Hadassa Katzav
 * @version 1.0
 */
public class MessageDAO {

    /**
     * Inserts a new chat message into the database.
     *
     * @param message the {@link Message} object containing board ID, user ID, and text content
     * @return true if the insertion affected one or more rows, false otherwise
     */
    public boolean addMessage(Message message) {
        String query = "INSERT INTO Message (BoardID, UserID, Content) VALUES (?, ?, ?)";

        // Use try-with-resources to automatically manage database connection and prepared statement closure
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            // Bind message properties to the SQL statement parameters
            pstmt.setInt(1, message.getBoardId());
            pstmt.setInt(2, message.getUserId());
            pstmt.setString(3, message.getContent());

            // Execute the update and verify that at least one row was successfully written
            int affectedRows = pstmt.executeUpdate();
            return affectedRows > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Retrieves all chat messages associated with a specific whiteboard ID,
     * ordered chronologically by their timestamp. Uses a SQL JOIN to fetch the sender's username.
     *
     * @param boardId the unique identifier of the target whiteboard
     * @return a list of {@link Message} objects belonging to the board
     */
    public List<Message> getMessagesByBoardId(int boardId) {
        List<Message> messages = new ArrayList<>();

        // SQL query joining the Message table with the User table to retrieve usernames directly
        String query = "SELECT m.ID, m.BoardID, m.UserID, u.Username, m.Content, m.Timestamp " +
                "FROM Message m " +
                "JOIN User u ON m.UserID = u.ID " +
                "WHERE m.BoardID = ? ORDER BY m.Timestamp ASC";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setInt(1, boardId);

            // Execute query and map result set rows into Message entity objects
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Message msg = new Message(
                            rs.getInt("ID"),
                            rs.getInt("BoardID"),
                            rs.getInt("UserID"),
                            rs.getString("Username"), // Username retrieved via JOIN
                            rs.getString("Content"),
                            rs.getTimestamp("Timestamp")
                    );
                    messages.add(msg);
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return messages;
    }
}