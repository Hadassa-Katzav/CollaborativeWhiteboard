package org.example;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * The DrawingElementDAO class handles all database operations and persistence logic
 * related to graphical drawing elements on whiteboards (such as shapes, lines, and text).
 *
 * <p>Key functionalities include:</p>
 * <ul>
 *   <li>Adding new drawing elements to a specific board with optional user attribution.</li>
 *   <li>Retrieving all drawing elements associated with a given board ID.</li>
 *   <li>Managing undo operations by popping or deleting the last added element.</li>
 *   <li>Clearing all drawing elements from a board in a single operation.</li>
 * </ul>
 *
 * @author Hadassa Katzav
 * @version 1.0
 */
public class DrawingElementDAO {

    /**
     * Adds a new drawing element to the database for a specific board.
     * Handles null or unassigned user IDs appropriately.
     *
     * @_param element the {@link DrawingElement} object to be persisted
     * @return true if the insert operation affected one or more rows, false otherwise
     */
    public static boolean addElement(DrawingElement element) {
        String sql = "INSERT INTO DrawingElement (BoardID, UserID, ElementType, ElementData) VALUES (?, ?, ?, ?)";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, element.getBoardId());
            // If user ID is not provided or invalid, set it as SQL NULL
            if (element.getUserId() <= 0) {
                pstmt.setNull(2, java.sql.Types.INTEGER);
            } else {
                pstmt.setInt(2, element.getUserId());
            }
            pstmt.setString(3, element.getElementType());
            pstmt.setString(4, element.getElementData());

            int rowsAffected = pstmt.executeUpdate();
            System.out.println("Drawing element added successfully. Rows affected: " + rowsAffected);
            return rowsAffected > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Retrieves all drawing elements belonging to a specific whiteboard.
     *
     * @_param boardId the unique identifier of the board
     * @_return a list of {@link DrawingElement} objects associated with the board
     */
    public static List<DrawingElement> getElementsByBoardId(int boardId) {
        List<DrawingElement> elements = new ArrayList<>();
        String sql = "SELECT * FROM DrawingElement WHERE BoardID = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, boardId);
            ResultSet rs = pstmt.executeQuery();

            // Map each database row to a DrawingElement object
            while (rs.next()) {
                int id = rs.getInt("ID");
                int bId = rs.getInt("BoardID");
                int uId = rs.getInt("UserID");
                String type = rs.getString("ElementType");
                String data = rs.getString("ElementData");
                Timestamp createdAt = rs.getTimestamp("CreatedAt");

                elements.add(new DrawingElement(id, bId, uId, type, data, createdAt));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return elements;
    }

    /**
     * Retrieves and removes the most recently added drawing element of a board,
     * returning the removed element object (or null if none exist).
     * Typically used on the server side to support Undo/Redo operations.
     *
     * @_param boardId the unique identifier of the board
     * @_return the popped {@link DrawingElement}, or null if the board has no elements
     */
    public static DrawingElement popLastElement(int boardId) {
        String selectSql = "SELECT * FROM DrawingElement WHERE BoardID = ? ORDER BY ID DESC LIMIT 1";
        String deleteSql = "DELETE FROM DrawingElement WHERE ID = ?";

        try (Connection conn = DatabaseManager.getConnection()) {
            DrawingElement element = null;

            // Step 1: Select the last element based on the highest ID
            try (PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {
                selectStmt.setInt(1, boardId);
                ResultSet rs = selectStmt.executeQuery();
                if (rs.next()) {
                    element = new DrawingElement(
                            rs.getInt("ID"),
                            rs.getInt("BoardID"),
                            rs.getInt("UserID"),
                            rs.getString("ElementType"),
                            rs.getString("ElementData"),
                            rs.getTimestamp("CreatedAt")
                    );
                }
            }

            // Step 2: Delete the retrieved element from the database if it exists
            if (element != null) {
                try (PreparedStatement deleteStmt = conn.prepareStatement(deleteSql)) {
                    deleteStmt.setInt(1, element.getId());
                    deleteStmt.executeUpdate();
                }
            }
            return element;

        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Deletes the most recently added drawing element from a board using a subquery.
     *
     * @_param boardId the unique identifier of the board
     * @_return true if an element was successfully deleted, false otherwise
     */
    public static boolean undoLastElement(int boardId) {
        String sql = "DELETE FROM DrawingElement WHERE ID = (SELECT MAX(ID) FROM DrawingElement WHERE BoardID = ?)";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, boardId);
            int affectedRows = pstmt.executeUpdate();
            System.out.println("Deleted rows count: " + affectedRows);
            return affectedRows > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Deletes all drawing elements associated with a specific board (Clear Board functionality).
     *
     * @_param boardId the unique identifier of the board to clear
     * @_return true if the operation succeeds, false otherwise
     */
    public static boolean clearBoard(int boardId) {
        String sql = "DELETE FROM DrawingElement WHERE BoardID = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, boardId);
            pstmt.executeUpdate();
            System.out.println("Board cleared successfully from database.");
            return true;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}