package org.example;

import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * The IClientCallback interface defines the remote callback methods that the server
 * can invoke directly on connected clients. This enables real-time synchronization
 * and event broadcasting across all participants sharing a whiteboard session.
 *
 * <p>By extending {@link Remote}, this interface allows the server to push updates
 * such as newly drawn elements, chat messages, or board resets to active clients
 * asynchronously.</p>
 *
 * @author Hadassa Katzav
 * @version 1.0
 */
public interface IClientCallback extends Remote {

    /**
     * Callback method invoked by the server when a new drawing element is created
     * by any participant, synchronizing the graphical update across all connected clients.
     *
     * @param elementType the type of the graphical element (e.g., Line, Rectangle, Text)
     * @param coordinates the coordinate and styling data of the element
     * @param color the color property of the element
     * @param orderIndex the sequence or layering order index of the element
     * @throws RemoteException if a remote communication error occurs
     */
    void onElementDrawn(String elementType, String coordinates, String color, int orderIndex) throws RemoteException;

    /**
     * Callback method invoked by the server when a new chat message is sent,
     * broadcasting the message content to all participants on the board.
     *
     * @param sender the username of the message sender
     * @param content the text content of the message
     * @throws RemoteException if a remote communication error occurs
     */
    void onMessageReceived(String sender, String content) throws RemoteException;

    /**
     * Callback method invoked by the server when a board is cleared,
     * instructing all connected clients to clear their local drawing canvas.
     *
     * @throws RemoteException if a remote communication error occurs
     */
    void onBoardCleared() throws RemoteException;
}