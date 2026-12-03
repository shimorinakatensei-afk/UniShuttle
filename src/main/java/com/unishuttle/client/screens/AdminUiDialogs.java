package com.unishuttle.client.screens;

import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.GridPane;

final class AdminUiDialogs {

    private AdminUiDialogs() { }

    static GridPane createFormGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 10, 10, 10));
        return grid;
    }

    static void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message == null || message.isBlank()
                ? "An unexpected error occurred." : message);
        alert.showAndWait();
    }

    static boolean confirmDelete(String title, String header) {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle(title);
        confirmation.setHeaderText(header);
        confirmation.setContentText("This action cannot be undone.");
        return confirmation.showAndWait().filter(ButtonType.OK::equals).isPresent();
    }
}
