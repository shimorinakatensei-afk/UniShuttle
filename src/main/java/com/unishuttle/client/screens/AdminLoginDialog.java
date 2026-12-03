package com.unishuttle.client.screens;

import javafx.event.ActionEvent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.util.Optional;

final class AdminLoginDialog {

    private AdminLoginDialog() { }

    static Optional<Credentials> show() {
        Dialog<Credentials> dialog = new Dialog<>();
        dialog.setTitle("Administrator Login");
        dialog.setHeaderText("Connect to the UniShuttle server");

        ButtonType loginButtonType = new ButtonType("Login", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(loginButtonType, ButtonType.CANCEL);

        TextField usernameField = new TextField();
        usernameField.setPromptText("admin1");
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password");

        GridPane grid = AdminUiDialogs.createFormGrid();
        grid.add(new Label("Username:"), 0, 0);
        grid.add(usernameField, 1, 0);
        grid.add(new Label("Password:"), 0, 1);
        grid.add(passwordField, 1, 1);
        dialog.getDialogPane().setContent(grid);

        Button loginButton = (Button) dialog.getDialogPane().lookupButton(loginButtonType);
        loginButton.addEventFilter(ActionEvent.ACTION, event -> {
            if (usernameField.getText().isBlank() || passwordField.getText().isBlank()) {
                AdminUiDialogs.showError("Missing credentials", "Enter both username and password.");
                event.consume();
            }
        });

        dialog.setResultConverter(button -> button == loginButtonType
                ? new Credentials(usernameField.getText().trim(), passwordField.getText())
                : null);

        return dialog.showAndWait();
    }

    record Credentials(String username, String password) { }
}
