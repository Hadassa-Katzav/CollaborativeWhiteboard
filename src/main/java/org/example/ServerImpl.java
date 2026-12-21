package org.example;

import java.rmi.server.UnicastRemoteObject;
import java.rmi.RemoteException;
import java.util.*;
import java.util.concurrent.*;

/**
 * The ServerImpl class implements the remote {@link ServerInterface} to handle
 * all server-side business logic, client registrations, whiteboard state synchronizations,
 * and real-time event broadcasting in a multi-threaded RMI environment.
 *
 * <p>Key architectural features include:</p>
 * <ul>
 *   <li>Thread-safe data structures using {@link ConcurrentHashMap} and {@link CopyOnWriteArrayList} to manage active clients and undo/redo states per board.</li>
 *   <li>Granular per-board locking mechanisms to ensure high concurrency without blocking independent whiteboard sessions.</li>
 *   <li>Seamless integration with Data Access Objects (DAOs) for persistent storage of drawing elements and chat messages.</li>
 *   <li>Robust error handling during remote client callback invocations to automatically prune disconnected sessions.</li>
 * </ul>
 *
 * @author Hadassa Katzav
 * @version 1.0
 */
public class ServerImpl extends UnicastRemoteObject implements ServerInterface {

    // Thread-safe map tracking connected client callback references for each individual board ID
    private final Map<Integer, List<IClientCallback>> boardClients = new ConcurrentHashMap<>();

    // Thread-safe map managing redo action stacks for each board ID
    private final Map<Integer, Deque<DrawingElement>> redoStacks = new ConcurrentHashMap<>();

    // Concurrent map providing granular, independent locks per board ID to prevent global synchronization bottlenecks
    private final ConcurrentMap<Integer, Object> boardLocks = new ConcurrentHashMap<>();

    private final DrawingElementDAO drawingElementDAO = new DrawingElementDAO();
    private final MessageDAO messageDAO = new MessageDAO();

    /**
     * Constructs the remote server implementation object and exports it on an anonymous port
     * using Java RMI mechanisms.
     *
     * @throws RemoteException if export or remote object initialization fails
     */
    public ServerImpl() throws RemoteException {
        super();
    }

    /**
     * Retrieves or creates a dedicated synchronization lock object for a specific board ID,
     * ensuring thread safety during drawing, undo, and redo operations.
     *
     * @param boardId the unique identifier of the target whiteboard
     * @return a unique lock object mapped to the specified board
     */
    private Object getBoardLock(int boardId) {
        return boardLocks.computeIfAbsent(boardId, id -> new Object());
    }

    /**
     * Registers a new client callback instance to a specific whiteboard session.
     *
     * @param boardId the unique identifier of the board the client is joining
     * @param client the remote client callback interface reference
     * @throws RemoteException if a remote communication error occurs
     */
    @Override
    public void registerClient(int boardId, IClientCallback client) throws RemoteException {
        boardClients.computeIfAbsent(boardId, k -> new CopyOnWriteArrayList<>()).add(client);
    }

    /**
     * Processes a new drawing element submitted by a client (integer order overload),
     * persists it to the database, clears the redo stack for the board, and broadcasts the update.
     *
     * @param boardId the target board identifier
     * @param type the graphical element type
     * @param coords the coordinate and shape data
     * @param color the color property of the element
     * @param order the sequence order index
     * @throws RemoteException if a remote communication error occurs
     */
    @Override
    public void sendDrawingElement(int boardId, String type, String coords, String color, int order) throws RemoteException {
        sendDrawingElement(boardId, type, coords, color, (double) order);
    }

    /**
     * Processes a new drawing element submitted by a client (double precision order overload).
     * Synchronized on a per-board lock to prevent race conditions.
     *
     * @param boardId the target board identifier
     * @param type the graphical element type
     * @param coords the coordinate and shape data
     * @param color the color property of the element
     * @param order the precision sequence order index
     * @throws RemoteException if a remote communication error occurs
     */
    @Override
    public void sendDrawingElement(int boardId, String type, String coords, String color, double order) throws RemoteException {
        synchronized (getBoardLock(boardId)) {
            // New drawing actions invalidate and clear any existing redo history for this board
            redoStacks.remove(boardId);

            DrawingElement element = new DrawingElement(boardId, type, coords, color, order);
            DrawingElementDAO.addElement(element);
        }

        // Broadcast the new drawing element to all other connected participants asynchronously
        broadcastElement(boardId, type, coords, color, order);
    }

    /**
     * Creates a new whiteboard session in the database.
     *
     * @param boardName the display name of the new board
     * @param ownerId the user ID of the board creator
     * @return the generated board ID, or -1 on failure
     * @throws RemoteException if a remote communication error occurs
     */
    @Override
    public int createBoard(String boardName, int ownerId) throws RemoteException {
        return BoardDAO.createBoard(boardName, ownerId);
    }

    /**
     * Handles incoming chat messages, resolves sender usernames to user IDs,
     * persists the message to the database, and broadcasts it to all board participants.
     *
     * @param boardId the target board identifier
     * @param sender the username of the message author
     * @param content the text content of the message
     * @throws RemoteException if a remote communication error occurs
     */
    @Override
    public void sendMessage(int boardId, String sender, String content) throws RemoteException {
        User user = UserDAO.getUserByUsername(sender);
        int userId = (user != null) ? user.getId() : 0;

        Message newMsg = new Message(boardId, userId, content);
        messageDAO.addMessage(newMsg);

        // Broadcast the message to all registered clients, safely pruning disconnected ones
        List<IClientCallback> clients = boardClients.get(boardId);
        if (clients != null) {
            List<IClientCallback> failedClients = new ArrayList<>();
            for (IClientCallback client : clients) {
                try {
                    client.onMessageReceived(sender, content);
                } catch (RemoteException e) {
                    failedClients.add(client);
                }
            }
            clients.removeAll(failedClients);
        }
    }

    /**
     * Executes an undo operation on the specified board by popping the last element
     * from the database, pushing it to the redo stack, and triggering a board refresh.
     *
     * @param boardId the target board identifier
     * @throws RemoteException if a remote communication error occurs
     */
    @Override
    public void undo(int boardId) throws RemoteException {
        synchronized (getBoardLock(boardId)) {
            DrawingElement removed = DrawingElementDAO.popLastElement(boardId);
            if (removed != null) {
                redoStacks.computeIfAbsent(boardId, k -> new ArrayDeque<>()).push(removed);
                broadcastBoardRefresh(boardId);
            }
        }
    }

    /**
     * Executes a redo operation by popping the most recently undone element from the redo stack,
     * re-adding it to the database, and triggering a board refresh.
     *
     * @param boardId the target board identifier
     * @throws RemoteException if a remote communication error occurs
     */
    @Override
    public void redo(int boardId) throws RemoteException {
        synchronized (getBoardLock(boardId)) {
            Deque<DrawingElement> stack = redoStacks.get(boardId);
            if (stack != null && !stack.isEmpty()) {
                DrawingElement element = stack.pop();
                DrawingElementDAO.addElement(element);
                broadcastBoardRefresh(boardId);
            }
        }
    }

    /**
     * Clears all drawing elements from a specific board and invalidates its redo history.
     *
     * @param boardId the target board identifier
     * @throws RemoteException if a remote communication error occurs
     */
    @Override
    public void clearBoard(int boardId) throws RemoteException {
        synchronized (getBoardLock(boardId)) {
            DrawingElementDAO.clearBoard(boardId);
            redoStacks.remove(boardId);
            broadcastBoardRefresh(boardId);
        }
    }

    /**
     * Helper method to broadcast a newly drawn graphical element to all connected clients on a board,
     * automatically detecting and removing dead RMI client stubs.
     *
     * @param boardId the target board identifier
     * @param type the element type
     * @param coords the element coordinates
     * @param color the element color
     * @param order the sequence order
     */
    private void broadcastElement(int boardId, String type, String coords, String color, double order) {
        List<IClientCallback> clients = boardClients.get(boardId);
        if (clients != null) {
            List<IClientCallback> failedClients = new ArrayList<>();
            for (IClientCallback client : clients) {
                try {
                    client.onElementDrawn(type, coords, color, (int) order);
                } catch (RemoteException e) {
                    failedClients.add(client);
                }
            }
            clients.removeAll(failedClients);
        }
    }

    /**
     * Helper method to broadcast a full board refresh / clear command to all connected clients,
     * automatically cleaning up unresponsive client connections.
     *
     * @param boardId the target board identifier
     */
    private void broadcastBoardRefresh(int boardId) {
        List<IClientCallback> clients = boardClients.get(boardId);
        if (clients != null) {
            List<IClientCallback> failedClients = new ArrayList<>();
            for (IClientCallback client : clients) {
                try {
                    client.onBoardCleared();
                } catch (RemoteException e) {
                    failedClients.add(client);
                }
            }
            clients.removeAll(failedClients);
        }
    }
}