package org.example;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.regex.Pattern;

/**
 * The RegisterView class represents the graphical user interface for user registration
 * in the collaborative whiteboard application.
 *
 * <p>Key functionalities include:</p>
 * <ul>
 *   <li>Rendering a structured UI card layout with input fields for username, password, and email.</li>
 *   <li>Enforcing strict client-side validation rules (field presence, minimum length requirements, and email format regex).</li>
 *   <li>Registering new users securely via {@link UserDAO} and handling duplicate username errors.</li>
 *   <li>Automating navigation flows back to the login screen or forward to the main dashboard upon successful registration.</li>
 * </ul>
 *
 * @author Hadassa Katzav
 * @version 1.0
 */
public class RegisterView {

    /** Regular expression pattern used for validating standard email address formats. */
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    /**
     * Initializes, configures, and displays the registration scene on the provided primary application stage.
     *
     * @param primaryStage the primary JavaFX stage (window) for this view
     * @param server the remote server interface reference required for subsequent view transitions
     */
    public void start(Stage primaryStage, ServerInterface server) {
        primaryStage.setTitle("Whiteboard - Register");

        // Input field for capturing the new username with customized styling
        TextField usernameField = new TextField();
        usernameField.setPromptText("Username");
        usernameField.setStyle("-fx-background-color: #3b4d5c; -fx-text-fill: white; -fx-prompt-text-fill: #a0aec0; -fx-padding: 10px; -fx-font-size: 12px;");

        // Password field for capturing the new user's secret credential securely
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password");
        passwordField.setStyle("-fx-background-color: #3b4d5c; -fx-text-fill: white; -fx-prompt-text-fill: #a0aec0; -fx-padding: 10px; -fx-font-size: 12px;");

        // Text field for capturing the user's email address for contact and account management
        TextField emailField = new TextField();
        emailField.setPromptText("Email");
        emailField.setStyle("-fx-background-color: #3b4d5c; -fx-text-fill: white; -fx-prompt-text-fill: #a0aec0; -fx-padding: 10px; -fx-font-size: 12px;");

        // Primary submission button to trigger account creation
        Button registerButton = new Button("Sign Up");
        registerButton.setMaxWidth(Double.MAX_VALUE);
        registerButton.setStyle("-fx-background-color: #2e8b57; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10px; -fx-cursor: hand;");

        // Navigation button allowing users to return to the login screen
        Button backButton = new Button("Back to Login");
        backButton.setMaxWidth(Double.MAX_VALUE);
        backButton.setStyle("-fx-background-color: #e2e8f0; -fx-text-fill: #2d3748; -fx-font-weight: bold; -fx-padding: 10px; -fx-cursor: hand;");

        // Status notification label for displaying validation errors or success messages
        Label statusLabel = new Label();
        statusLabel.setStyle("-fx-text-fill: red;");

        // Handle navigation back to the login view stage
        backButton.setOnAction(e -> {
            primaryStage.close();
            Stage loginStage = new Stage();
            new LoginView().start(loginStage, server);
        });

        // Handle registration validation logic and database persistence workflow
        registerButton.setOnAction(e -> {
            String username = usernameField.getText().trim();
            String password = passwordField.getText().trim();
            String email = emailField.getText().trim();

            // Validation check: Ensure all mandatory text fields are populated
            if (username.isEmpty() || password.isEmpty() || email.isEmpty()) {
                statusLabel.setStyle("-fx-text-fill: red;");
                statusLabel.setText("Please fill in all fields.");
                return;
            }

            // Validation check: Enforce minimum length constraint for the username
            if (username.length() < 3) {
                statusLabel.setStyle("-fx-text-fill: red;");
                statusLabel.setText("Username must be at least 3 characters.");
                return;
            }

            // Validation check: Enforce minimum security length constraint for the password
            if (password.length() < 6) {
                statusLabel.setStyle("-fx-text-fill: red;");
                statusLabel.setText("Password must be at least 6 characters.");
                return;
            }

            // Validation check: Verify email structure against standard regex pattern rules
            if (!EMAIL_PATTERN.matcher(email).matches()) {
                statusLabel.setStyle("-fx-text-fill: red;");
                statusLabel.setText("Please enter a valid email address.");
                return;
            }

            // Instantiate user object and attempt registration persistence via database DAO
            User newUser = new User(username, password, email);
            boolean success = UserDAO.registerUser(newUser);

            if (success) {
                statusLabel.setStyle("-fx-text-fill: green;");
                statusLabel.setText("Registration successful! Redirecting...");

                // Automatic transition phase: Retrieve user record and launch the Dashboard view
                User createdUser = UserDAO.getUserByUsername(username);
                if (createdUser != null) {
                    primaryStage.close();
                    Stage dashboardStage = new Stage();
                    new DashboardView().display(dashboardStage, createdUser, server);
                }
            } else {
                // Registration failure handling (e.g., username collision or database error)
                statusLabel.setStyle("-fx-text-fill: red;");
                statusLabel.setText("Username already exists or error occurred.");
            }
        });

        // Central card layout container packing all form elements vertically with uniform spacing
        VBox cardBox = new VBox(15, usernameField, passwordField, emailField, registerButton, backButton, statusLabel);
        cardBox.setAlignment(Pos.CENTER);
        cardBox.setPadding(new Insets(30));
        cardBox.setMaxWidth(350);
        cardBox.setMaxHeight(380);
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

        // Root layout pane combining top controls and the centered registration card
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