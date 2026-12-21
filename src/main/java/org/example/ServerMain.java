package org.example;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

/**
 * The ServerMain class serves as the main bootstrap and execution entry point
 * for the collaborative whiteboard RMI server application.
 *
 * <p>Key responsibilities of this class include:</p>
 * <ul>
 *   <li>Initializing and verifying the database schema by calling {@link DatabaseManager#createTables()} upon startup.</li>
 *   <li>Creating and hosting an RMI registry instance on the default network port 1099.</li>
 *   <li>Instantiating the remote {@link ServerImpl} service and binding it to the registry
 *       under the lookup name "WhiteboardServer" to accept incoming client connections.</li>
 * </ul>
 *
 * @author Hadassa Katzav
 * @version 1.0
 */
public class ServerMain {

    /**
     * The main application execution method that starts the database backend and the RMI server registry.
     *
     * @param args command-line arguments passed to the server application
     */
    public static void main(String[] args) {
        try {
            // Step 1: Ensure all mandatory database tables are created and structured correctly upon server boot
            DatabaseManager.createTables();
            System.out.println("Database tables checked/created successfully.");

            // Step 2: Initialize the local RMI registry on port 1099 and bind the remote whiteboard server instance
            Registry registry = LocateRegistry.createRegistry(1099);
            ServerImpl server = new ServerImpl();
            registry.rebind("WhiteboardServer", server);

            System.out.println("RMI Server is running and listening on port 1099...");

        } catch (Exception e) {
            // Handle startup errors gracefully by printing diagnostics to the standard error stream
            System.out.println("Failed to start RMI Server:");
            e.printStackTrace();
        }
    }
}