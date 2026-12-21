package org.example;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.scene.layout.Priority;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.rmi.Naming;
import java.util.ArrayList;
import java.util.List;

/**
 * The WhiteboardView class manages the primary graphical user interface (GUI)
 * for the collaborative whiteboard session, built using JavaFX.
 *
 * <p>It implements the remote {@link IClientCallback} interface to receive real-time
 * broadcasted events from the RMI server (such as drawing updates, chat messages, and board clears).</p>
 *
 * <p>Key functionalities include:</p>
 * <ul>
 *   <li>Interactive drawing tools (Freehand lines, rectangles, circles, and text insertion).</li>
 *   <li>Real-time synchronization across connected network clients via remote method invocations.</li>
 *   <li>Integrated live chat panel communicating directly with the backend database and server broadcast.</li>
 *   <li>Export capabilities supporting image formats (PNG/JPG) via JavaFX snapshot conversion.</li>
 * </ul>
 *
 * @author Student
 * @version 2.0
 */
public class WhiteboardView extends UnicastRemoteObject implements IClientCallback {

    private ServerInterface server;
    private int boardId;
    private String username;
    private Canvas canvas;
    private GraphicsContext gc;
    private TextArea chatArea;
    private ColorPicker colorPicker;

    private List<double[]> currentStrokePoints = new ArrayList<>();

    private String currentTool = "Line";
    private double startX, startY;
    private WritableImage baseSnapshot;
    private CheckBox fillCheckBox;

    /**
     * Constructs a new WhiteboardView instance and exports it as a remote RMI object
     * to receive callbacks from the server.
     *
     * @throws RemoteException if object export fails
     */
    public WhiteboardView() throws RemoteException {
        super();
    }

    /**
     * Initializes and displays the graphical whiteboard window, establishing the RMI connection,
     * registering the client callback, and setting up all UI layout controls and event handlers.
     *
     * @param stage the primary JavaFX stage for this view
     * @param username the username of the active participant
     * @param boardId the unique whiteboard identifier
     * @param boardName the display name of the whiteboard session
     */
    public void display(Stage stage, String username, int boardId, String boardName) {
        this.username = username;
        this.boardId = boardId;

        stage.setTitle("Collaborative Whiteboard - " + boardName + " (User: " + username + ")");

        try {
            server = (ServerInterface) Naming.lookup("rmi://localhost:1099/WhiteboardServer");
            server.registerClient(boardId, this);
        } catch (Exception e) {
            e.printStackTrace();
        }

        Button backButton = new Button("🔙 Back");
        backButton.setOnAction(e -> {
            stage.close();
            Stage dashboardStage = new Stage();
            User currentUser = UserDAO.getUserByUsername(username);
            new DashboardView().display(dashboardStage, currentUser, server);
        });

        // --- Vertical Toolbar Setup ---
        ToggleGroup toolGroup = new ToggleGroup();
        ToggleButton lineToolBtn = new ToggleButton("╱");
        ToggleButton rectToolBtn = new ToggleButton("▢");
        ToggleButton circleToolBtn = new ToggleButton("○");
        ToggleButton textToolBtn = new ToggleButton("T");

        ToggleButton[] tools = {lineToolBtn, rectToolBtn, circleToolBtn, textToolBtn};
        for (ToggleButton btn : tools) {
            btn.setToggleGroup(toolGroup);
            btn.setPrefSize(40, 40);
            btn.setStyle("-fx-background-color: #3b4d5c; -fx-text-fill: white; -fx-font-size: 16px; -fx-cursor: hand;");
        }
        lineToolBtn.setSelected(true);

        lineToolBtn.setOnAction(e -> currentTool = "Line");
        rectToolBtn.setOnAction(e -> currentTool = "Rectangle");
        circleToolBtn.setOnAction(e -> currentTool = "Circle");
        textToolBtn.setOnAction(e -> currentTool = "Text");

        fillCheckBox = new CheckBox("Fill");
        fillCheckBox.setStyle("-fx-text-fill: #3b4d5c; -fx-font-weight: bold;");

        VBox toolBar = new VBox(10, lineToolBtn, rectToolBtn, circleToolBtn, textToolBtn, new Separator(), fillCheckBox);
        toolBar.setPadding(new Insets(10));
        toolBar.setAlignment(Pos.TOP_CENTER);
        toolBar.setStyle("-fx-background-color: #eceff1;");

        Button undoBtn = new Button("Undo");


        Button redoBtn = new Button("Redo");
        Button clearBtn = new Button("Clear");
        Button exportBtn = new Button("Export");
        colorPicker = new ColorPicker(Color.BLACK);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox topBar = new HBox(10, backButton, colorPicker, spacer, undoBtn, redoBtn, clearBtn, exportBtn);
        topBar.setPadding(new Insets(10));
        topBar.setAlignment(Pos.CENTER_LEFT);

        // --- Canvas Initialization ---
        canvas = new Canvas(650, 400);
        gc = canvas.getGraphicsContext2D();
        gc.setLineWidth(2.0);
        redrawCanvasLocally();

        colorPicker.setOnAction(e -> gc.setStroke(colorPicker.getValue()));

        undoBtn.setOnAction(e -> {
            try {
                if (server != null) server.undo(boardId);
            } catch (RemoteException ex) {
                ex.printStackTrace();
            }
        });

        redoBtn.setOnAction(e -> {
            try {
                if (server != null) server.redo(boardId);
            } catch (RemoteException ex) {
                ex.printStackTrace();
            }
        });

        clearBtn.setOnAction(e -> {
            try {
                if (server != null) server.clearBoard(boardId);
            } catch (RemoteException ex) {
                ex.printStackTrace();
            }
        });

        exportBtn.setOnAction(e -> exportBoard(stage));

        // --- Mouse Event Handling for Drawing ---
        canvas.addEventHandler(MouseEvent.MOUSE_PRESSED, e -> {
            startX = e.getX();
            startY = e.getY();

            if (currentTool.equals("Line")) {
                currentStrokePoints.clear();
                currentStrokePoints.add(new double[]{startX, startY});
            } else if (currentTool.equals("Rectangle") || currentTool.equals("Circle")) {
                baseSnapshot = canvas.snapshot(new SnapshotParameters(), null);
            }
        });

        canvas.addEventHandler(MouseEvent.MOUSE_DRAGGED, e -> {
            if (currentTool.equals("Line")) {
                double currentX = e.getX();
                double currentY = e.getY();
                if (!currentStrokePoints.isEmpty()) {
                    double[] last = currentStrokePoints.get(currentStrokePoints.size() - 1);
                    gc.setStroke(colorPicker.getValue());
                    gc.strokeLine(last[0], last[1], currentX, currentY);
                }
                currentStrokePoints.add(new double[]{currentX, currentY});

            } else if (currentTool.equals("Rectangle") || currentTool.equals("Circle")) {
                if (baseSnapshot == null) return;
                gc.drawImage(baseSnapshot, 0, 0);

                double x = Math.min(startX, e.getX());
                double y = Math.min(startY, e.getY());
                double w = Math.abs(e.getX() - startX);
                double h = Math.abs(e.getY() - startY);

                gc.setStroke(colorPicker.getValue());
                if (currentTool.equals("Rectangle")) {
                    gc.strokeRect(x, y, w, h);
                } else {
                    gc.strokeOval(x, y, w, h);
                }
            }
        });

        canvas.addEventHandler(MouseEvent.MOUSE_RELEASED, e -> {
            if (currentTool.equals("Line")) {
                if (currentStrokePoints.size() < 2) {
                    currentStrokePoints.clear();
                    return;
                }
                String colorHex = colorPicker.getValue().toString();
                String data = encodeStroke(currentStrokePoints, colorHex);
                sendElement("Line", data);
                currentStrokePoints.clear();

            } else if (currentTool.equals("Rectangle") || currentTool.equals("Circle")) {
                double x = Math.min(startX, e.getX());
                double y = Math.min(startY, e.getY());
                double w = Math.abs(e.getX() - startX);
                double h = Math.abs(e.getY() - startY);
                baseSnapshot = null;

                if (w < 2 || h < 2) {
                    redrawCanvasLocally();
                    return;
                }

                String colorHex = colorPicker.getValue().toString();
                boolean filled = fillCheckBox.isSelected();
                String data = colorHex + "|" + filled + "|" + x + "," + y + "," + w + "," + h;
                sendElement(currentTool, data);
            }
        });

        canvas.addEventHandler(MouseEvent.MOUSE_CLICKED, e -> {
            if (!currentTool.equals("Text")) return;

            TextInputDialog dialog = new TextInputDialog();
            dialog.setTitle("Add Text");
            dialog.setHeaderText(null);
            dialog.setContentText("Enter text:");
            dialog.showAndWait().ifPresent(text -> {
                if (text.trim().isEmpty()) return;
                String colorHex = colorPicker.getValue().toString();
                String data = colorHex + "|" + e.getX() + "," + e.getY() + "|" + text;
                sendElement("Text", data);
            });
        });

        // --- Chat Panel Setup ---
        chatArea = new TextArea();
        chatArea.setEditable(false);
        chatArea.setPrefHeight(90);

        MessageDAO messageDAO = new MessageDAO();
        List<Message> messages = messageDAO.getMessagesByBoardId(boardId);
        for (Message m : messages) {
            String senderName = m.getUsername();
            if (senderName == null || senderName.isEmpty()) senderName = "User";
            chatArea.appendText(senderName + ": " + m.getContent() + "\n");
        }

        TextField messageField = new TextField();
        messageField.setPromptText("Type a message...");
        Button sendButton = new Button("Send");
        HBox.setHgrow(messageField, Priority.ALWAYS);

        sendButton.setOnAction(e -> {
            String text = messageField.getText();
            if (!text.isEmpty()) {
                User currentUser = UserDAO.getUserByUsername(username);
                String actualSenderName = (currentUser != null) ? currentUser.getUsername() : username;
                try {
                    if (server != null) server.sendMessage(boardId, actualSenderName, text);
                } catch (RemoteException ex) {
                    ex.printStackTrace();
                }
                messageField.clear();
            }
        });

        HBox messageInputBox = new HBox(5, messageField, sendButton);
        VBox chatBox = new VBox(5, chatArea, messageInputBox);
        chatBox.setPadding(new Insets(10));
        chatBox.setStyle("-fx-background-color: transparent;");

        // --- Layout Integration ---
        BorderPane root = new BorderPane();
        root.setTop(topBar);
        root.setLeft(toolBar);
        root.setCenter(canvas);
        root.setBottom(chatBox);

        Scene scene = new Scene(root, 750, 660);
        stage.setScene(scene);
        stage.show();
    }

    /**
     * Helper method to send a newly created drawing element to the remote server.
     */
    private void sendElement(String type, String data) {
        try {
            if (server != null) {
                server.sendDrawingElement(boardId, type, data, colorPicker.getValue().toString(), 0);
            }
        } catch (RemoteException ex) {
            ex.printStackTrace();
        }
    }

    /**
     * Encodes a list of stroke coordinates into a single serialized string format.
     */
    private String encodeStroke(List<double[]> points, String colorHex) {
        StringBuilder sb = new StringBuilder(colorHex);
        for (double[] p : points) sb.append("|").append(p[0]).append(",").append(p[1]);
        return sb.toString();
    }


    /**
     * Renders a freehand stroke path onto the canvas graphics context.
     */
    private void drawStroke(String elementData) {
        if (elementData == null) return;
        String[] parts = elementData.split("\\|");
        if (parts.length < 3) return;
        try {
            Color col = Color.web(parts[0]);
            gc.setStroke(col);
            double prevX = 0, prevY = 0;
            boolean hasPrev = false;
            for (int i = 1; i < parts.length; i++) {
                String[] xy = parts[i].split(",");
                if (xy.length < 2) continue;
                double x = Double.parseDouble(xy[0]);
                double y = Double.parseDouble(xy[1]);
                if (hasPrev) gc.strokeLine(prevX, prevY, x, y);
                prevX = x;
                prevY = y;
                hasPrev = true;
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * Renders a rectangle shape onto the canvas graphics context.
     */
    private void drawRectangle(String elementData) {
        if (elementData == null) return;
        try {
            String[] parts = elementData.split("\\|");
            if (parts.length < 3) return;
            Color col = Color.web(parts[0]);
            boolean filled = Boolean.parseBoolean(parts[1]);
            String[] xywh = parts[2].split(",");
            double x = Double.parseDouble(xywh[0]);
            double y = Double.parseDouble(xywh[1]);
            double w = Double.parseDouble(xywh[2]);
            double h = Double.parseDouble(xywh[3]);

            if (filled) {
                gc.setFill(col);
                gc.fillRect(x, y, w, h);
            } else {
                gc.setStroke(col);
                gc.strokeRect(x, y, w, h);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * Renders an oval or circle shape onto the canvas graphics context.
     */
    private void drawCircle(String elementData) {
        if (elementData == null) return;
        try {
            String[] parts = elementData.split("\\|");
            if (parts.length < 3) return;
            Color col = Color.web(parts[0]);
            boolean filled = Boolean.parseBoolean(parts[1]);
            String[] xywh = parts[2].split(",");
            double x = Double.parseDouble(xywh[0]);
            double y = Double.parseDouble(xywh[1]);
            double w = Double.parseDouble(xywh[2]);
            double h = Double.parseDouble(xywh[3]);

            if (filled) {
                gc.setFill(col);
                gc.fillOval(x, y, w, h);
            } else {
                gc.setStroke(col);
                gc.strokeOval(x, y, w, h);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * Renders text content onto the canvas graphics context at specified coordinates.
     */
    private void drawText(String elementData) {
        if (elementData == null) return;
        try {
            String[] parts = elementData.split("\\|", 3);
            if (parts.length < 3) return;
            Color col = Color.web(parts[0]);
            String[] xy = parts[1].split(",");
            double x = Double.parseDouble(xy[0]);
            double y = Double.parseDouble(xy[1]);
            String text = parts[2];

            gc.setFill(col);
            gc.fillText(text, x, y);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * Dispatches drawing element rendering based on its type string identifier.
     */
    private void drawElementByType(String type, String data) {
        if (type == null) return;
        switch (type) {
            case "Line":
                drawStroke(data);
                break;
            case "Rectangle":
                drawRectangle(data);
                break;
            case "Circle":
                drawCircle(data);
                break;
            case "Text":
                drawText(data);
                break;
            default:
                break;
        }
    }

    /**
     * Clears and redraws the entire canvas locally by fetching all persistent elements from the database.
     */
    private void redrawCanvasLocally() {
        gc.setFill(Color.WHITE);
        gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        List<DrawingElement> elements = DrawingElementDAO.getElementsByBoardId(boardId);
        for (DrawingElement el : elements) {
            drawElementByType(el.getElementType(), el.getElementData());
        }
        if (colorPicker != null) gc.setStroke(colorPicker.getValue());
    }

    /**
     * Exports the current whiteboard canvas content into an image file (PNG or JPG).
     */
    private void exportBoard(Stage stage) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Export Board");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("PNG Image", "*.png"),
                new FileChooser.ExtensionFilter("JPG Image", "*.jpg")
        );
        fileChooser.setInitialFileName("whiteboard.png");

        File file = fileChooser.showSaveDialog(stage);
        if (file == null) {
            return;
        }

        try {
            SnapshotParameters params = new SnapshotParameters();
            WritableImage fxImage = canvas.snapshot(params, null);

            int width = (int) fxImage.getWidth();
            int height = (int) fxImage.getHeight();
            PixelReader reader = fxImage.getPixelReader();

            boolean isJpg = file.getName().toLowerCase().endsWith(".jpg")
                    || file.getName().toLowerCase().endsWith(".jpeg");

            int imageType = isJpg ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB;
            BufferedImage bufferedImage = new BufferedImage(width, height, imageType);

            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int argb = reader.getArgb(x, y);
                    if (isJpg) {
                        int alpha = (argb >> 24) & 0xff;
                        int red = (argb >> 16) & 0xff;
                        int green = (argb >> 8) & 0xff;
                        int blue = argb & 0xff;
                        red = (red * alpha + 255 * (255 - alpha)) / 255;
                        green = (green * alpha + 255 * (255 - alpha)) / 255;
                        blue = (blue * alpha + 255 * (255 - alpha)) / 255;
                        int rgb = (red << 16) | (green << 8) | blue;
                        bufferedImage.setRGB(x, y, rgb);
                    } else {
                        bufferedImage.setRGB(x, y, argb);
                    }
                }
            }

            String format = isJpg ? "jpg" : "png";
            boolean written = ImageIO.write(bufferedImage, format, file);
            if (!written) {
                throw new IOException("No suitable writer found for format: " + format);
            }

            Alert alert = new Alert(Alert.AlertType.INFORMATION, "Board exported successfully!");
            alert.showAndWait();
        } catch (IOException ex) {
            ex.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR, "Error exporting board: " + ex.getMessage());
            alert.showAndWait();
        }
    }

    /**
     * Remote callback implementation invoked by the server when another client draws an element.
     */
    @Override
    public void onElementDrawn(String type, String coords, String color, int order) throws RemoteException {
        Platform.runLater(() -> {
            drawElementByType(type, coords);
            if (colorPicker != null) gc.setStroke(colorPicker.getValue());
        });
    }

    /**
     * Remote callback implementation invoked by the server when a new chat message arrives.
     */
    @Override
    public void onMessageReceived(String sender, String content) throws RemoteException {
        Platform.runLater(() -> chatArea.appendText(sender + ": " + content + "\n"));
    }

    /**
     * Remote callback implementation invoked by the server when the whiteboard canvas is cleared or reset.
     */
    @Override
    public void onBoardCleared() throws RemoteException {
        Platform.runLater(this::redrawCanvasLocally);
    }
}