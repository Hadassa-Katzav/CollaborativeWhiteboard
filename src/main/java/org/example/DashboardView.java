package org.example;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import java.rmi.RemoteException;
import java.util.List;
import java.util.Optional;

/**
 * The DashboardView class represents the main user interface dashboard of the application.
 * It displays a table of all available collaborative whiteboards, along with their creators
 * and participant counts.
 *
 * <p>Key functionalities include:</p>
 * <ul>
 *   <li>Displaying a list of boards with real-time metadata.</li>
 *   <li>Allowing users to join an existing board (registering participation and opening the whiteboard view).</li>
 *   <li>Enabling users to create a new board via an interactive dialog connected to the RMI server.</li>
 *   <li>Providing board deletion capabilities strictly restricted to the board's owner (with case-insensitive username validation).</li>
 *   <li>Handling user disconnection and returning to the login screen.</li>
 * </ul>
 *
 * @author Hadassa Katzav
 * @version 1.0
 */
public class DashboardView {

    /**
     * Displays the main dashboard scene on the primary application stage.
     *
     * @param stage the primary window stage
     * @param currentUser the currently logged-in user object
     * @param server the remote server interface reference
     */
    public void display(Stage stage, User currentUser, ServerInterface server) {
        stage.setTitle("Collaborative Whiteboard - Dashboard");

        // Welcome label displaying the current user's username
        Label welcomeLabel = new Label("Hello " + currentUser.getUsername());
        welcomeLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        // Disconnect button to return to the login screen
        Button disconnectButton = new Button("Disconnect");
        disconnectButton.setOnAction(e -> {
            stage.close();
            Stage loginStage = new Stage();
            new LoginView().start(loginStage, server);
        });

        HBox topBar = new HBox(50, welcomeLabel, disconnectButton);

        // Button to trigger the creation of a new board
        Button newBoardButton = new Button("New Board");
        newBoardButton.setStyle("-fx-background-color: #2e8b57; -fx-text-fill: white; -fx-font-weight: bold;");

        TableView<Board> table = new TableView<>();

        // Column for board names
        TableColumn<Board, String> nameCol = new TableColumn<>("Name");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("boardName"));

        // Column for creators' names
        TableColumn<Board, String> creatorCol = new TableColumn<>("Creator");
        creatorCol.setCellValueFactory(new PropertyValueFactory<>("creatorName"));

        // Column for participant counts
        TableColumn<Board, Integer> participantsCol = new TableColumn<>("Participants");
        participantsCol.setCellValueFactory(new PropertyValueFactory<>("participantsCount"));

        // Column for joining an existing board
        TableColumn<Board, Void> joinCol = new TableColumn<>("Join");
        joinCol.setCellFactory(param -> new TableCell<>() {
            private final Button joinBtn = new Button("Join");
            {
                joinBtn.setStyle("-fx-background-color: #3b4d5c; -fx-text-fill: white; -fx-font-weight: bold;");
                joinBtn.setOnAction(event -> {
                    Board board = getTableView().getItems().get(getIndex());

                    // Register the user as a participant in the database
                    BoardDAO.addParticipant(board.getId(), currentUser.getId());

                    try {
                        Stage whiteboardStage = new Stage();
                        new WhiteboardView().display(whiteboardStage, currentUser.getUsername(), board.getId(), board.getBoardName());
                        stage.close();
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        showAlert("Connection Error", "Could not open the board. Please check your connection to the server and try again.");
                    }
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : joinBtn);
            }
        });

        // Helper Runnable to refresh and reload table data from the database
        Runnable refreshTable = () -> {
            table.getItems().clear();
            List<Board> boards = BoardDAO.getAllBoardsWithDetails();
            table.getItems().addAll(boards);
        };

        // Column for deleting boards with ownership validation
        TableColumn<Board, Void> deleteCol = new TableColumn<>("Delete");
        deleteCol.setCellFactory(param -> new TableCell<>() {
            private final Button deleteBtn = new Button("Delete");
            {
                deleteBtn.setOnAction(event -> {
                    Board board = getTableView().getItems().get(getIndex());

                    // Case-insensitive ownership check
                    boolean isOwner = (board.getOwnerId() == currentUser.getId()) ||
                            (board.getCreatorName() != null && board.getCreatorName().equalsIgnoreCase(currentUser.getUsername()));

                    if (isOwner) {
                        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                        confirm.setTitle("Delete Board");
                        confirm.setHeaderText("Are you sure you want to delete '" + board.getBoardName() + "'?");

                        Optional<ButtonType> result = confirm.showAndWait();
                        if (result.isPresent() && result.get() == ButtonType.OK) {
                            boolean success = BoardDAO.deleteBoard(board.getId());
                            if (success) {
                                refreshTable.run(); // Refresh table upon successful deletion
                            } else {
                                showAlert("Error", "Failed to delete the board from the database.");
                            }
                        }
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Board board = getTableView().getItems().get(getIndex());
                    setGraphic(deleteBtn);

                    // Enable/disable and style delete button based on user ownership
                    boolean isOwner = (board.getOwnerId() == currentUser.getId()) ||
                            (board.getCreatorName() != null && board.getCreatorName().equalsIgnoreCase(currentUser.getUsername()));

                    if (isOwner) {
                        deleteBtn.setDisable(false);
                        deleteBtn.setStyle("-fx-background-color: #d9534f; -fx-text-fill: white; -fx-font-weight: bold;");
                    } else {
                        deleteBtn.setDisable(true);
                        deleteBtn.setStyle("-fx-background-color: #d3d3d3; -fx-text-fill: #888888; -fx-font-weight: bold;");
                    }
                }
            }
        });

        // Add all columns to the table view
        table.getColumns().addAll(nameCol, creatorCol, participantsCol, joinCol, deleteCol);

        // Initial load of table data
        refreshTable.run();

        // Handle new board creation action
        newBoardButton.setOnAction(e -> {
            TextInputDialog dialog = new TextInputDialog();
            dialog.setTitle("Create New Board");
            dialog.setHeaderText("Create a new collaborative whiteboard");
            dialog.setContentText("Board Name:");

            Optional<String> result = dialog.showAndWait();
            result.ifPresent(boardName -> {
                if (boardName == null || boardName.trim().isEmpty()) {
                    showAlert("Invalid Name", "Board name cannot be empty.");
                    return;
                }
                try {
                    int newBoardId = server.createBoard(boardName.trim(), currentUser.getId());
                    if (newBoardId != -1) {
                        refreshTable.run(); // Refresh table to display the new board immediately
                    } else {
                        showAlert("Error", "Failed to create board in the database.");
                    }
                } catch (RemoteException ex) {
                    ex.printStackTrace();
                    showAlert("Network Error", "Could not connect to server.");
                }
            });
        });

        // Layout arrangement using VBox and HBox containers
        VBox vbox = new VBox(15, topBar, newBoardButton, new Label("Panels in the system"), table);
        vbox.setPadding(new Insets(20));

        Scene scene = new Scene(vbox, 730, 450);
        stage.setScene(scene);
        stage.show();
    }

    /**
     * Helper method to display error alert dialogs to the user.
     *
     * @param title the title of the alert window
     * @param message the content message of the alert
     */
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
