package org.example;

import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * The ServerInterface defines the remote API contract for the collaborative whiteboard server,
 * enabling clients to execute remote method invocations (RMI) over the network.
 *
 * <p>Key functionalities exposed by this interface include:</p>
 * <ul>
 *   <li>Client registration for real-time event broadcasting on specific boards.</li>
 *   <li>Submission of new drawing elements (with both integer and double precision sequence ordering).</li>
 *   <li>Real-time chat messaging between whiteboard participants.</li>
 *   <li>Board state manipulations including clearing, undoing, and redoing actions.</li>
 *   <li>Creation of new whiteboard sessions linked to an owner user ID.</li>
 * </ul>
 *
 * @author Hadassa Katzav
 * @version 1.0
 */
public interface ServerInterface extends Remote {

    /**
     * Registers a remote client callback instance to a specific whiteboard session,
     * allowing the server to push real-time updates back to the client.
     *
     * @param boardId the unique identifier of the target whiteboard
     * @param client the remote client callback reference implementing {@link IClientCallback}
     * @throws RemoteException if a remote communication error occurs
     */
    void registerClient(int boardId, IClientCallback client) throws RemoteException;

    /**
     * Submits a new drawing element to the specified whiteboard (integer order overload).
     *
     * @param boardId the target whiteboard identifier
     * @param type the graphical element type (e.g., line, circle, freehand)
     * @param coords the coordinate data string defining the geometry of the element
     * @param color the color property of the element
     * @param order the sequence order index for rendering priority
     * @throws RemoteException if a remote communication error occurs
     */
    void sendDrawingElement(int boardId, String type, String coords, String color, int order) throws RemoteException;

    /**
     * Submits a new chat message to the specified whiteboard session.
     *
     * @param boardId the target whiteboard identifier
     * @param sender the username of the message author
     * @param content the text content of the message
     * @throws RemoteException if a remote communication error occurs
     */
    void sendMessage(int boardId, String sender, String content) throws RemoteException;

    /**
     * Clears all drawing elements from the specified whiteboard session.
     *
     * @param boardId the target whiteboard identifier
     * @throws RemoteException if a remote communication error occurs
     */
    void clearBoard(int boardId) throws RemoteException;

    /**
     * Reverts the most recent drawing action on the specified whiteboard (Undo operation).
     *
     * @param boardId the target whiteboard identifier
     * @throws RemoteException if a remote communication error occurs
     */
    void undo(int boardId) throws RemoteException;

    /**
     * Re-applies the last undone drawing action on the specified whiteboard (Redo operation).
     *
     * @param boardId the target whiteboard identifier
     * @throws RemoteException if a remote communication error occurs
     */
    void redo(int boardId) throws RemoteException;

    /**
     * Submits a new drawing element to the specified whiteboard with high precision sequence ordering (double precision overload).
     *
     * @param boardId the target whiteboard identifier
     * @param type the graphical element type
     * @param coords the coordinate data string
     * @param color the color property
     * @param order the precision sequence order index
     * @throws RemoteException if a remote communication error occurs
     */
    void sendDrawingElement(int boardId, String type, String coords, String color, double order) throws RemoteException;

    /**
     * Creates a new whiteboard session in the database and returns its assigned unique identifier.
     *
     * @param boardName the display name of the new whiteboard
     * @param ownerId the user ID of the creator
     * @return the generated board ID, or a negative value upon failure
     * @throws RemoteException if a remote communication error occurs
     */
    int createBoard(String boardName, int ownerId) throws RemoteException;
}