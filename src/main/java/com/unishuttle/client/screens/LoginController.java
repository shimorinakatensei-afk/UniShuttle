package com.unishuttle.client.screens;

import com.unishuttle.client.ClientMain;
import com.unishuttle.client.Connection;
import com.unishuttle.client.ServerData;
import com.unishuttle.exception.LoginException;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.io.IOException;

public class LoginController {

    @FXML
    private TextField serverField;

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Button loginButton;

    @FXML
    private Label messageLabel;

    // Called when the button is clicked or Enter is pressed
    @FXML
    private void onLogin() {
        String server = serverField.getText().trim();
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        String problem = validate(server, username, password);
        if (problem != null) {
            showError(problem);
            return;
        }

        loginButton.setDisable(true);
        messageLabel.setText("Connecting...");

        // Network work runs on its own thread so the window does not freeze
        Thread loginThread = new Thread(() -> login(server, username, password), "login");
        loginThread.setDaemon(true);
        loginThread.start();
    }

    // Returns an error message, or null when the input is fine
    static String validate(String server, String username, String password) {
        if (server.isEmpty()) {
            return "Please enter the server address.";
        }
        if (username.isEmpty() || password.isEmpty()) {
            return "Please enter your username and password.";
        }
        // ';' separates fields in our protocol, so it cannot be part of a value
        if (username.contains(";") || password.contains(";")) {
            return "Username and password cannot contain ';'.";
        }
        return null;
    }

    // Runs on the login thread, never on the JavaFX thread
    private void login(String server, String username, String password) {
        try {
            Connection connection = connectTo(server);
            String role = ServerData.login(connection, username, password);

            // Only the JavaFX thread may change the screen
            Platform.runLater(() -> openScreenFor(role));

        } catch (LoginException e) {
            Platform.runLater(() -> showError(e.getMessage()));

        } catch (IOException e) {
            // Forget the broken connection so the next try connects again
            ClientMain.setConnection(null);
            Platform.runLater(() -> showError("Cannot reach the server at " + server + ":"
                    + ClientMain.SERVER_PORT + ". Is it running?"));
        }
    }

    // Reuses the open connection after a wrong password, otherwise connects
    private Connection connectTo(String server) throws IOException {
        Connection connection = ClientMain.getConnection();

        if (connection == null || connection.isClosed()) {
            connection = new Connection(server, ClientMain.SERVER_PORT);
            ClientMain.setConnection(connection);
        }

        return connection;
    }

    private void openScreenFor(String role) {
        try {
            switch (role) {
                case "STUDENT":
                    ClientMain.showScreen("student.fxml");
                    break;

                case "DRIVER":
                    ClientMain.showScreen("driver.fxml");
                    break;

                case "ADMIN":
                    if (ClientMain.hasScreen("admin.fxml")) {
                        ClientMain.showScreen("admin.fxml");
                    } else {
                        showError("The admin screen is not part of this client yet.");
                    }
                    break;

                default:
                    showError("Unknown role: " + role);
                    break;
            }
        } catch (IOException e) {
            showError("Could not open the screen: " + e.getMessage());
        }
    }

    private void showError(String message) {
        messageLabel.setText(message);
        loginButton.setDisable(false);
    }
}