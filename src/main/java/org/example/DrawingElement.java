package org.example;

import java.sql.Timestamp;

/**
 * The DrawingElement class represents a graphical shape or element drawn on a whiteboard
 * (such as a line, rectangle, text, etc.). It holds metadata regarding its association
 * with a board and a user, along with the specific drawing data and creation timestamp.
 *
 * <p>This class provides multiple constructors to support various initialization scenarios,
 * ranging from full database record reconstruction to creating new elements dynamically
 * prior to persistence.</p>
 *
 * @author Hadassa Katzav
 * @version 1.0
 */
public class DrawingElement {
    private int id;
    private int boardId;
    private int userId;
    private String elementType; // e.g., Line, Rectangle, Text, etc.
    private String elementData;   // JSON or string format representing shape coordinates, colors, and properties
    private Timestamp createdAt;

    /**
     * Full constructor used when retrieving existing drawing elements directly from the database.
     *
     * @param id the unique identifier of the drawing element
     * @param boardId the unique identifier of the board the element belongs to
     * @param userId the unique identifier of the user who created the element
     * @param elementType the type of the graphical element
     * @param elementData the coordinate and styling data of the element
     * @param createdAt the timestamp when the element was created
     */
    public DrawingElement(int id, int boardId, int userId, String elementType, String elementData, Timestamp createdAt) {
        this.id = id;
        this.boardId = boardId;
        this.userId = userId;
        this.elementType = elementType;
        this.elementData = elementData;
        this.createdAt = createdAt;
    }

    /**
     * Constructor used for creating a new drawing element before database insertion
     * (including specific user attribution).
     *
     * @param boardId the unique identifier of the target board
     * @param userId the unique identifier of the creating user
     * @param elementType the type of the graphical element
     * @param elementData the coordinate and styling data
     */
    public DrawingElement(int boardId, int userId, String elementType, String elementData) {
        this.boardId = boardId;
        this.userId = userId;
        this.elementType = elementType;
        this.elementData = elementData;
    }

    /**
     * Constructor for creating a new drawing element without a specific user ID,
     * assigning a default value of 0 for the user.
     *
     * @param boardId the unique identifier of the target board
     * @param elementType the type of the graphical element
     * @param elementData the coordinate and styling data
     */
    public DrawingElement(int boardId, String elementType, String elementData) {
        this.boardId = boardId;
        this.userId = 0;
        this.elementType = elementType;
        this.elementData = elementData;
    }

    /**
     * Specialized constructor used by server methods (such as sendDrawingElement)
     * to handle incoming drawing actions with flexible parameters.
     * Note: Color and size properties are typically encoded directly inside the elementData/coords string.
     *
     * @param boardId the unique identifier of the target board
     * @param type the type of the graphical element
     * @param coords the coordinate and property string
     * @param color the color property (integrated into coordinates/data)
     * @param size the stroke size property
     */
    public DrawingElement(int boardId, String type, String coords, String color, double size) {
        this.boardId = boardId;
        this.userId = 0;
        this.elementType = type;
        this.elementData = coords;
    }

    // Getters
    public int getId() { return id; }
    public int getBoardId() { return boardId; }
    public int getUserId() { return userId; }
    public String getElementType() { return elementType; }
    public String getElementData() { return elementData; }
    public Timestamp getCreatedAt() { return createdAt; }
}