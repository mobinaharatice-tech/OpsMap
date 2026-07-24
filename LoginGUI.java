package com.opsmap.client;

import com.opsmap.models.User;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import java.util.HashMap;
import java.util.Map;

public class LoginGUI extends Application {
    private Client client;
    private Map<String, User> registeredUsers = new HashMap<>();
    private Stage primaryStage;
    private VBox root;

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;

        // Connect to server
        client = new Client();
        boolean connected = client.connect("localhost", 5555);

        if (!connected) {
            showError("Cannot connect to server. Please try again later.");
            return;
        }

        primaryStage.setTitle("OpsMap - Security Check");

        root = new VBox(20);
        root.setPadding(new Insets(40));
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: #1a1a2e;");

        showSuspectPage();

        Scene scene = new Scene(root, 500, 400);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private void showSuspectPage() {
        root.getChildren().clear();

        Label suspectLabel = new Label("⚠️  YOU LOOK SUSPICIOUS!  ⚠️");
        suspectLabel.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        suspectLabel.setTextFill(Color.RED);

        Label infoLabel = new Label("System Access Requires Identity Verification");
        infoLabel.setFont(Font.font("Arial", 14));
        infoLabel.setTextFill(Color.LIGHTGRAY);

        // Options
        Label questionLabel = new Label("What do you want to do?");
        questionLabel.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        questionLabel.setTextFill(Color.WHITE);

        HBox buttonBox = new HBox(20);
        buttonBox.setAlignment(Pos.CENTER);

        Button registerBtn = new Button("REGISTER");
        registerBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 10 20;");
        registerBtn.setOnAction(e -> showRegisterPage());

        Button loginBtn = new Button("LOGIN");
        loginBtn.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 10 20;");
        loginBtn.setOnAction(e -> showLoginPage());

        buttonBox.getChildren().addAll(registerBtn, loginBtn);

        // Warning
        Label warningLabel = new Label("Note: You must register first before you can login!");
        warningLabel.setFont(Font.font("Arial", FontWeight.BOLD, 12));
        warningLabel.setTextFill(Color.ORANGE);

        root.getChildren().addAll(suspectLabel, infoLabel, new Separator(),
                questionLabel, buttonBox, warningLabel);
    }

    private void showRegisterPage() {
        root.getChildren().clear();

        Label titleLabel = new Label("Register Your Identity");
        titleLabel.setFont(Font.font("Arial", FontWeight.BOLD, 20));
        titleLabel.setTextFill(Color.WHITE);

        GridPane grid = new GridPane();
        grid.setAlignment(Pos.CENTER);
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        // Username
        Label userLabel = new Label("Username:");
        userLabel.setTextFill(Color.WHITE);
        GridPane.setConstraints(userLabel, 0, 0);
        TextField userInput = new TextField();
        userInput.setPromptText("Choose a username");
        userInput.setPrefWidth(200);
        GridPane.setConstraints(userInput, 1, 0);

        // Password
        Label passLabel = new Label("Password:");
        passLabel.setTextFill(Color.WHITE);
        GridPane.setConstraints(passLabel, 0, 1);
        PasswordField passInput = new PasswordField();
        passInput.setPromptText("Choose a password");
        GridPane.setConstraints(passInput, 1, 1);

        // Confirm Password
        Label confirmLabel = new Label("Confirm Password:");
        confirmLabel.setTextFill(Color.WHITE);
        GridPane.setConstraints(confirmLabel, 0, 2);
        PasswordField confirmInput = new PasswordField();
        confirmInput.setPromptText("Confirm password");
        GridPane.setConstraints(confirmInput, 1, 2);

        // Role
        Label roleLabel = new Label("Role:");
        roleLabel.setTextFill(Color.WHITE);
        GridPane.setConstraints(roleLabel, 0, 3);
        ComboBox<String> roleCombo = new ComboBox<>();
        roleCombo.getItems().addAll("Commander", "Operations Manager", "Team Member", "Recon", "Medic");
        roleCombo.setValue("Team Member");
        GridPane.setConstraints(roleCombo, 1, 3);

        // Status label
        Label statusLabel = new Label("");
        statusLabel.setTextFill(Color.YELLOW);
        GridPane.setConstraints(statusLabel, 0, 4, 2, 1);

        // Buttons
        HBox buttonBox = new HBox(10);
        buttonBox.setAlignment(Pos.CENTER);

        Button registerBtn = new Button("Complete Registration");
        registerBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white;");
        registerBtn.setOnAction(e -> {
            String username = userInput.getText().trim();
            String password = passInput.getText().trim();
            String confirm = confirmInput.getText().trim();
            String role = roleCombo.getValue();

            // Validation
            if (username.isEmpty() || password.isEmpty() || confirm.isEmpty()) {
                statusLabel.setText("All fields are required!");
                return;
            }

            if (!password.equals(confirm)) {
                statusLabel.setText("Passwords don't match!");
                return;
            }

            if (registeredUsers.containsKey(username)) {
                statusLabel.setText("Username already exists!");
                return;
            }

            if (password.length() < 6) {
                statusLabel.setText("Password must be at least 6 characters!");
                return;
            }

            // Register user
            User newUser = new User(username, password, role);
            registeredUsers.put(username, newUser);

            statusLabel.setText("✅ Registration successful! You are no longer a suspect!\nClick 'Back' to return.");

        });

        Button backBtn = new Button("Back");
        backBtn.setStyle("-fx-background-color: #757575; -fx-text-fill: white;");
        backBtn.setOnAction(e -> showSuspectPage());

        buttonBox.getChildren().addAll(backBtn, registerBtn);
        GridPane.setConstraints(buttonBox, 0, 5, 2, 1);

        grid.getChildren().addAll(userLabel, userInput, passLabel, passInput,
                confirmLabel, confirmInput, roleLabel, roleCombo,
                statusLabel, buttonBox);

        root.getChildren().addAll(titleLabel, grid);
    }

    private void showLoginPage() {
        root.getChildren().clear();

        Label titleLabel = new Label("Login to OpsMap");
        titleLabel.setFont(Font.font("Arial", FontWeight.BOLD, 20));
        titleLabel.setTextFill(Color.WHITE);

        GridPane grid = new GridPane();
        grid.setAlignment(Pos.CENTER);
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        // Username
        Label userLabel = new Label("Username:");
        userLabel.setTextFill(Color.WHITE);
        GridPane.setConstraints(userLabel, 0, 0);
        TextField userInput = new TextField();
        userInput.setPromptText("Enter your username");
        userInput.setPrefWidth(200);
        GridPane.setConstraints(userInput, 1, 0);

        // Password
        Label passLabel = new Label("Password:");
        passLabel.setTextFill(Color.WHITE);
        GridPane.setConstraints(passLabel, 0, 1);
        PasswordField passInput = new PasswordField();
        passInput.setPromptText("Enter your password");
        GridPane.setConstraints(passInput, 1, 1);

        // Status label
        Label statusLabel = new Label("");
        statusLabel.setTextFill(Color.YELLOW);
        GridPane.setConstraints(statusLabel, 0, 2, 2, 1);

        // Buttons
        HBox buttonBox = new HBox(10);
        buttonBox.setAlignment(Pos.CENTER);

        Button loginBtn = new Button("Login");
        loginBtn.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white;");
        loginBtn.setOnAction(e -> {
            String username = userInput.getText().trim();
            String password = passInput.getText().trim();

            if (username.isEmpty() || password.isEmpty()) {
                statusLabel.setText("Please enter username and password!");
                return;
            }

            // Check if user exists
            if (!registeredUsers.containsKey(username)) {
                statusLabel.setText("❌ User not found! Register first!");
                return;
            }

            User user = registeredUsers.get(username);

            // Check password
            if (!user.getPassword().equals(password)) {
                statusLabel.setText("❌ Incorrect password!");
                return;
            }

            // Successful login
            statusLabel.setText("✅ Access granted! Launching OpsMap...");

            try {
                System.setProperty("app.username", username);
                System.setProperty("app.role", user.getRole());
                MapGUI mapGUI = new MapGUI();
                Stage mapStage = new Stage();
                mapGUI.start(mapStage);
                primaryStage.close();
            } catch (Exception ex) {
                statusLabel.setText("Error launching map: " + ex.getMessage());
                ex.printStackTrace();
            }
        });

        Button backBtn = new Button("Back");
        backBtn.setStyle("-fx-background-color: #757575; -fx-text-fill: white;");
        backBtn.setOnAction(e -> showSuspectPage());

        Button registerBtn = new Button("Need to Register?");
        registerBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #4CAF50; -fx-border-color: #4CAF50;");
        registerBtn.setOnAction(e -> showRegisterPage());

        buttonBox.getChildren().addAll(backBtn, loginBtn, registerBtn);
        GridPane.setConstraints(buttonBox, 0, 3, 2, 1);

        grid.getChildren().addAll(userLabel, userInput, passLabel, passInput,
                statusLabel, buttonBox);

        root.getChildren().addAll(titleLabel, grid);
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}