package org.example;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * The BoardDAO class handles all database operations and persistence logic
 * related to drawing boards. It interacts with the database to create, retrieve,
 * and delete boards, as well as manage participant associations and cascading cleanup.
 *
 * <p>This class implements the Data Access Object pattern to separate the business
 * logic from the underlying SQL database interactions.</p>
 *
 * @author Hadassa Katzav
 * @version 1.0
 */
public class BoardDAO {

    /**
     * Creates a new drawing board in the database.
     *
     * @param boardName the name of the new board
     * @param ownerId the user ID of the board creator
     * @return the auto-generated board ID if successful, or -1 if an error occurs
     */
    public static int createBoard(String boardName, int ownerId) {
        String sql = "INSERT INTO Board (BoardName, OwnerID) VALUES (?, ?)";

        // Establish connection and prepare the SQL statement with generated keys support
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setString(1, boardName);
            pstmt.setInt(2, ownerId);
            pstmt.executeUpdate();

            // Retrieve the newly generated primary key (Board ID)
            try (ResultSet rs = pstmt.getGeneratedKeys()) {
                if (rs.next()) {
                    int newId = rs.getInt(1);
                    System.out.println("Board created successfully: " + boardName + " (ID=" + newId + ")");
                    return newId;
                }
            }
            return -1;

        } catch (SQLException e) {
            e.printStackTrace();
            return -1;
        }
    }

    /**
     * Registers a user as a participant on a specific board.
     * Uses "INSERT IGNORE" to safely handle duplicate entries without throwing an exception.
     *
     * @param boardId the unique identifier of the board
     * @param userId the unique identifier of the user joining the board
     * @return true if the operation succeeds, false otherwise
     */
    public static boolean addParticipant(int boardId, int userId) {
        String sql = "INSERT IGNORE INTO BoardParticipant (BoardID, UserID) VALUES (?, ?)";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, boardId);
            pstmt.setInt(2, userId);
            pstmt.executeUpdate();
            return true;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Retrieves all boards from the database along with supplementary details,
     * such as the creator's username and the total count of active participants.
     *
     * @return a list of {@link Board} objects populated with display metadata
     */
    public static List<Board> getAllBoardsWithDetails() {
        List<Board> boards = new ArrayList<>();
        // SQL query utilizing JOIN with User table and a subquery to count participants
        String sql = "SELECT b.ID, b.BoardName, b.OwnerID, b.CreatedAt, u.Username AS CreatorName, " +
                "(SELECT COUNT(*) FROM BoardParticipant bp WHERE bp.BoardID = b.ID) AS ParticipantsCount " +
                "FROM Board b " +
                "LEFT JOIN User u ON b.OwnerID = u.ID " +
                "ORDER BY b.ID";

        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            // Map each row in the ResultSet to a Board object and add it to the list
            while (rs.next()) {
                boards.add(new Board(
                        rs.getInt("ID"),
                        rs.getString("BoardName"),
                        rs.getInt("OwnerID"),
                        rs.getTimestamp("CreatedAt"),
                        rs.getString("CreatorName"),
                        rs.getInt("ParticipantsCount")
                ));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return boards;
    }

    /**
     * Deletes a board and all associated dependent records (participants, messages,
     * and drawing elements) to maintain referential integrity.
     *
     * @param boardId the unique identifier of the board to be deleted
     * @return true if all deletion steps complete successfully, false otherwise
     */
    public static boolean deleteBoard(int boardId) {
        String deleteParticipants = "DELETE FROM BoardParticipant WHERE BoardID = ?";
        String deleteMessages = "DELETE FROM Message WHERE BoardID = ?";
        String deleteElements = "DELETE FROM DrawingElement WHERE BoardID = ?";
        String deleteBoard = "DELETE FROM Board WHERE ID = ?";

        try (Connection conn = DatabaseManager.getConnection()) {
            // Delete related participants first
            try (PreparedStatement p1 = conn.prepareStatement(deleteParticipants)) {
                p1.setInt(1, boardId);
                p1.executeUpdate();
            }
            // Delete related chat messages
            try (PreparedStatement p2 = conn.prepareStatement(deleteMessages)) {
                p2.setInt(1, boardId);
                p2.executeUpdate();
            }
            // Delete related drawing elements/shapes
            try (PreparedStatement p3 = conn.prepareStatement(deleteElements)) {
                p3.setInt(1, boardId);
                p3.executeUpdate();
            }
            // Finally, delete the board itself
            try (PreparedStatement p4 = conn.prepareStatement(deleteBoard)) {
                p4.setInt(1, boardId);
                p4.executeUpdate();
            }
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}