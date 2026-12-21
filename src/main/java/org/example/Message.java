package org.example;

import java.sql.Timestamp;

/**
 * The Message class represents a chat message entity sent within a specific whiteboard session.
 *
 * <p>This entity holds details regarding:</p>
 * <ul>
 *   <li>Unique identifiers for the message, the associated whiteboard, and the sending user.</li>
 *   <li>The username of the sender (optionally retrieved via database joins for UI display purposes).</li>
 *   <li>The text content of the message and its creation timestamp.</li>
 * </ul>
 *
 * <p>Multiple constructors are provided to support different initialization contexts,
 * ranging from complete database record reconstruction to new message creation.</p>
 *
 * @author Hadassa Katzav
 * @version 1.0
 */
public class Message {
    private int id;
    private int boardId;
    private int userId;
    private String username; // Username field added for convenient UI rendering
    private String content;
    private Timestamp timestamp;

    /**
     * Full constructor including the sender's username, typically used when retrieving
     * messages from the database using a JOIN query between Message and User tables.
     *
     * @param id the unique identifier of the message
     * @param boardId the unique identifier of the target whiteboard
     * @param userId the unique identifier of the user who sent the message
     * @param username the username of the message sender
     * @param content the text content of the message
     * @param timestamp the exact time when the message was recorded
     */
    public Message(int id, int boardId, int userId, String username, String content, Timestamp timestamp) {
        this.id = id;
        this.boardId = boardId;
        this.userId = userId;
        this.username = username;
        this.content = content;
        this.timestamp = timestamp;
    }

    /**
     * Standard constructor without a direct username field, used for historical record reconstruction
     * where user details are managed separately.
     *
     * @param id the unique identifier of the message
     * @param boardId the unique identifier of the target whiteboard
     * @param userId the unique identifier of the user who sent the message
     * @param content the text content of the message
     * @param timestamp the exact time when the message was recorded
     */
    public Message(int id, int boardId, int userId, String content, Timestamp timestamp) {
        this.id = id;
        this.boardId = boardId;
        this.userId = userId;
        this.content = content;
        this.timestamp = timestamp;
    }

    /**
     * Lightweight constructor used prior to database insertion when creating a brand-new message instance.
     *
     * @param boardId the unique identifier of the target whiteboard
     * @param userId the unique identifier of the sending user
     * @param content the text content of the message
     */
    public Message(int boardId, int userId, String content) {
        this.boardId = boardId;
        this.userId = userId;
        this.content = content;
    }

    /**
     * Returns the unique identifier of the message.
     *
     * @return the message ID
     */
    public int getId() { return id; }

    /**
     * Returns the unique identifier of the whiteboard where the message was sent.
     *
     * @return the board ID
     */
    public int getBoardId() { return boardId; }

    /**
     * Returns the unique identifier of the user who authored the message.
     *
     * @return the user ID
     */
    public int getUserId() { return userId; }

    /**
     * Returns the username of the sender.
     *
     * @return the sender's username string
     */
    public String getUsername() { return username; }

    /**
     * Returns the textual content of the message.
     *
     * @return the message content
     */
    public String getContent() { return content; }

    /**
     * Returns the timestamp indicating when the message was created.
     *
     * @return the creation timestamp
     */
    public Timestamp getTimestamp() { return timestamp; }
}