package org.example;

import javafx.application.Application;
import javafx.stage.Stage;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

/**
 * The Main class serves as the entry point for the collaborative whiteboard client application.
 *
 * <p>This class extends JavaFX's {@link Application} lifecycle and is responsible for:</p>
 * <ul>
 *   <li>Establishing a remote connection to the RMI server registry running on localhost at port 1099.</li>
 *   <li>Looking up the remote {@link ServerInterface} instance bound under the name "WhiteboardServer".</li>
 *   <li>Initializing the primary JavaFX stage and launching the initial {@link LoginView} interface.</li>
 *   <li>Handling potential network or RMI lookup failures gracefully with console logging.</li>
 * </ul>
 *
 * @author Hadassa Katzav
 * @version 1.0
 */
public class Main extends Application {

    /**
     * The main entry point for all JavaFX applications, called after the system is ready.
     *
     * @param primaryStage the primary stage for this application, onto which the application scene can be set
     */
    @Override
    public void start(Stage primaryStage) {
        System.out.println("Starting Collaborative Whiteboard Client...");

        try {
            // Locate and connect to the RMI registry running on localhost at the default port 1099
            Registry registry = LocateRegistry.getRegistry("localhost", 1099);

            // Retrieve the remote server interface stub from the registry
            ServerInterface server = (ServerInterface) registry.lookup("WhiteboardServer");

            // Initialize the login screen view and pass the primary stage and server reference
            LoginView loginView = new LoginView();
            loginView.start(primaryStage, server);

        } catch (Exception e) {
            // Print the stack trace for debugging and notify the user about connection issues
            e.printStackTrace();
            System.out.println("Could not connect to the RMI server.");
        }
    }

    /**
     * The main method acts as the standard Java application launcher, delegating to JavaFX launch.
     *
     * @param args command-line arguments passed to the application
     */
    public static void main(String[] args) {
        // Launch and initialize the JavaFX runtime environment
        launch(args);
    }
}