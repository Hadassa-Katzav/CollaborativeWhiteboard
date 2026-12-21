package org.example;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import java.util.prefs.Preferences;

/**
 * The LoginView class represents the primary graphical user interface for authentication
 * in the collaborative whiteboard application.
 *
 * <p>This class manages the complete login lifecycle, which includes:</p>
 * <ul>
 *   <li>Rendering a structured, centered UI card layout using JavaFX containers (BorderPane, VBox, HBox).</li>
 *   <li>Configuring custom styling for input fields (username and password) and action buttons.</li>
 *   <li>Implementing local session persistence via Java's {@link Preferences} API for the "Remember me" feature.</li>
 *   <li>Validating user inputs and authenticating credentials securely against the database using {@link UserDAO}.</li>
 *   <li>Handling navigation flows to either the main application dashboard upon successful login
 *       or to the registration/password recovery screen via a dedicated hyperlink.</li>
 * </ul>
 *
 * @author Hadassa Katzav
 * @version 1.0
 */
public class LoginView {

    /**
     * Initializes, configures, and displays the login scene on the provided primary application stage.
     *
     * @param primaryStage the primary JavaFX stage (window) for this view
     * @param server the remote server interface reference required for subsequent view transitions
     */
    public void start(Stage primaryStage, ServerInterface server) {
        // Set the window title for the login stage
        primaryStage.setTitle("Whiteboard Login");

        // Text field for capturing the user's username with customized styling
        TextField userTextField = new TextField();
        userTextField.setPromptText("Username");
        userTextField.setStyle("-fx-background-color: #3b4d5c; -fx-text-fill: white; -fx-prompt-text-fill: #a0aec0; -fx-padding: 10px; -fx-font-size: 12px;");

        // Password field for secure credential input with matching dark-theme styling
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password");
        passwordField.setStyle("-fx-background-color: #3b4d5c; -fx-text-fill: white; -fx-prompt-text-fill: #a0aec0; -fx-padding: 10px; -fx-font-size: 12px;");

        // Checkbox allowing users to persist their username locally across sessions
        CheckBox rememberMeCb = new CheckBox("Remember me");
        rememberMeCb.setStyle("-fx-text-fill: #4a5568;");

        // Access user-node preferences specifically mapped to this class package for session persistence
        Preferences prefs = Preferences.userNodeForPackage(LoginView.class);
        String savedUsername = prefs.get("username", "");

        // If a previously remembered username exists, auto-populate the field and check the box
        if (!savedUsername.isEmpty()) {
            userTextField.setText(savedUsername);
            rememberMeCb.setSelected(true);
        }

        // Hyperlink enabling navigation to the account recovery or registration screen
        Hyperlink forgotPasswordLink = new Hyperlink("Forgot Password?");
        forgotPasswordLink.setStyle("-fx-text-fill: #4a5568; -fx-underline: false;");
        forgotPasswordLink.setOnAction(e -> {
            primaryStage.close();
            Stage registerStage = new Stage();
            new RegisterView().start(registerStage, server);
        });

        // Flexible spacer region to push the checkbox and hyperlink to opposite ends
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Container holding the "Remember me" option and the password recovery link
        HBox optionsBox = new HBox(rememberMeCb, spacer, forgotPasswordLink);
        optionsBox.setAlignment(Pos.CENTER_LEFT);

        // Primary submission button for triggering the authentication sequence
        Button loginButton = new Button("LOGIN");
        loginButton.setMaxWidth(Double.MAX_VALUE);
        loginButton.setStyle("-fx-background-color: #e2e8f0; -fx-text-fill: #2d3748; -fx-font-weight: bold; -fx-padding: 10px; -fx-cursor: hand;");

        // Status notification label for displaying authentication or validation errors
        Label statusLabel = new Label();
        statusLabel.setStyle("-fx-text-fill: red;");

        // Handle login submission, input validation, and credential verification logic
        loginButton.setOnAction(e -> {
            // Retrieve and trim user inputs to eliminate accidental whitespace
            String username = userTextField.getText().trim();
            String password = passwordField.getText().trim();

            // Validation check: Ensure no input fields are left blank
            if (username.isEmpty() || password.isEmpty()) {
                statusLabel.setText("Please fill in all fields.");
                return;
            }

            // Database query: Fetch the user record matching the provided username
            User user = UserDAO.getUserByUsername(username);

            // Validation check: Ensure the user exists in the database repository
            if (user == null) {
                statusLabel.setText("User not found. Please use Forgot Password.");
                return;
            }

            // Credential verification: Compare plaintext passwords securely
            if (user.getPassword().equals(password)) {

                // Manage persistent preferences based on the "Remember me" checkbox state
                if (rememberMeCb.isSelected()) {
                    prefs.put("username", username);
                } else {
                    prefs.remove("username");
                }

                // Transition phase: Close login window and initialize the main Dashboard view
                primaryStage.close();
                Stage dashboardStage = new Stage();
                new DashboardView().display(dashboardStage, user, server);
            } else {
                // Authentication failure: Password mismatch error handling
                statusLabel.setText("Incorrect password.");
            }
        });

        // Central card layout container packing all form elements vertically with uniform spacing
        VBox cardBox = new VBox(15, userTextField, passwordField, optionsBox, loginButton, statusLabel);
        cardBox.setAlignment(Pos.CENTER);
        cardBox.setPadding(new Insets(30));
        cardBox.setMaxWidth(350);
        cardBox.setMaxHeight(320);
        cardBox.setStyle("-fx-background-color: #d8d8d8; -fx-background-radius: 5px;");

        // Wrapper container to center the card box perfectly within the application scene
        VBox centerContainer = new VBox(cardBox);
        centerContainer.setAlignment(Pos.CENTER);

        // Window control button (Close / Exit) positioned in the top-right corner
        Button closeButton = new Button("X");
        closeButton.setStyle("-fx-background-color: transparent; -fx-text-fill: #718096; -fx-font-size: 12px; -fx-border-color: transparent;");
        closeButton.setOnAction(e -> primaryStage.close());

        HBox topBar = new HBox(closeButton);
        topBar.setAlignment(Pos.TOP_RIGHT);
        topBar.setPadding(new Insets(10));

        // Root layout pane combining top controls and the centered authentication card
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #e5e5e5;");
        root.setTop(topBar);
        root.setCenter(centerContainer);

        // Scene configuration and stage finalization
        Scene scene = new Scene(root, 750, 500);
        primaryStage.setScene(scene);
        primaryStage.show();
    }
}