package org.example;

import javafx.application.Application;
import javafx.stage.Stage;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

/**
 * The AppLauncher class serves as the main entry point for the client-side application.
 * It extends JavaFX's {@link Application} and is responsible for initializing the graphical user interface (GUI)
 * and establishing a network connection with the remote RMI server.
 *
 * <p>Key responsibilities include:</p>
 * <ul>
 *   <li>Locating the RMI Registry on the local machine (port 1099).</li>
 *   <li>Looking up the remote {@link ServerInterface} bound under the name "WhiteboardServer".</li>
 *   <li>Launching the initial login screen ({@link LoginView}) and passing the server reference to it.</li>
 * </ul>
 *
 * @author Hadassa Katzav
 * @version 1.0
 */
public class AppLauncher extends Application {

    @Override
    public void start(Stage primaryStage) {
        try {
            // Locate the RMI registry running on localhost at the default port 1099
            Registry registry = LocateRegistry.getRegistry("localhost", 1099);

            // Look up the remote server object using its binding name
            ServerInterface server = (ServerInterface) registry.lookup("WhiteboardServer");

            // Initialize the login view and pass the primary stage and the server reference
            LoginView loginView = new LoginView();
            loginView.start(primaryStage, server);

        } catch (Exception e) {
            // Print the stack trace and log an error message if the connection fails
            e.printStackTrace();
            System.out.println("Could not connect to the RMI server.");
        }
    }

    public static void main(String[] args) {
        // Launch the JavaFX application lifecycle
        launch(args);
    }
}