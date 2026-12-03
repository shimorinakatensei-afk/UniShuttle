package com.unishuttle.client.screens;

import com.unishuttle.client.connection.AdminDataService;
import com.unishuttle.model.Stop;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

final class StopManagementView extends AdminManagementView {

    private final TableView<Stop> table = new TableView<>();

    StopManagementView(
            AdminDataService service,
            ObservableList<Stop> stops,
            Consumer<AdminDataService.DashboardData> onDataLoaded,
            Consumer<String> onStatusChanged,
            Consumer<Exception> onFailure) {

        super(service, onDataLoaded, onStatusChanged, onFailure);
        configureTable(stops);

        Button addButton = new Button("Add");
        Button editButton = new Button("Edit");
        Button deleteButton = new Button("Delete");
        addButton.setOnAction(event -> showStopDialog(null));
        editButton.setOnAction(event -> editSelectedStop());
        deleteButton.setOnAction(event -> deleteSelectedStop());

        getChildren().addAll(table, new HBox(10, addButton, editButton, deleteButton));
        VBox.setVgrow(table, Priority.ALWAYS);
    }

    private void configureTable(ObservableList<Stop> stops) {
        TableColumn<Stop, Integer> idColumn = new TableColumn<>("ID");
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        TableColumn<Stop, String> nameColumn = new TableColumn<>("Name");
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        TableColumn<Stop, Double> latitudeColumn = new TableColumn<>("Latitude");
        latitudeColumn.setCellValueFactory(new PropertyValueFactory<>("latitude"));
        TableColumn<Stop, Double> longitudeColumn = new TableColumn<>("Longitude");
        longitudeColumn.setCellValueFactory(new PropertyValueFactory<>("longitude"));

        table.getColumns().addAll(idColumn, nameColumn, latitudeColumn, longitudeColumn);
        table.setItems(stops);
        table.setPlaceholder(new Label("No stops available."));
    }

    private void showStopDialog(Stop selectedStop) {
        boolean adding = selectedStop == null;
        Dialog<StopForm> dialog = new Dialog<>();
        dialog.setTitle(adding ? "Add Stop" : "Edit Stop");
        dialog.setHeaderText(adding ? "Enter the new stop details" : "Update stop details");

        ButtonType saveType = new ButtonType(adding ? "Add" : "Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        TextField nameField = new TextField(adding ? "" : selectedStop.getName());
        nameField.setPromptText("University Library");
        TextField latitudeField = new TextField(adding ? "" : String.valueOf(selectedStop.getLatitude()));
        latitudeField.setPromptText("41.339");
        TextField longitudeField = new TextField(adding ? "" : String.valueOf(selectedStop.getLongitude()));
        longitudeField.setPromptText("69.3356");

        GridPane grid = AdminUiDialogs.createFormGrid();
        grid.add(new Label("Stop name:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Latitude:"), 0, 1);
        grid.add(latitudeField, 1, 1);
        grid.add(new Label("Longitude:"), 0, 2);
        grid.add(longitudeField, 1, 2);
        dialog.getDialogPane().setContent(grid);

        Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                double latitude = Double.parseDouble(latitudeField.getText().trim());
                double longitude = Double.parseDouble(longitudeField.getText().trim());
                new Stop(adding ? 0 : selectedStop.getId(), nameField.getText(), latitude, longitude);
            } catch (NumberFormatException e) {
                showError("Invalid coordinates", "Latitude and longitude must be valid numbers.");
                event.consume();
            } catch (IllegalArgumentException e) {
                showError("Invalid stop details", e.getMessage());
                event.consume();
            }
        });

        dialog.setResultConverter(button -> {
            if (button != saveType) {
                return null;
            }
            return new StopForm(nameField.getText().trim(),
                    Double.parseDouble(latitudeField.getText().trim()),
                    Double.parseDouble(longitudeField.getText().trim()));
        });

        dialog.showAndWait().ifPresent(form -> {
            if (adding) {
                runMutation("Adding stop...", "Stop added successfully.",
                        client -> client.addStop(form.name(), form.latitude(), form.longitude()));
            } else {
                runMutation("Updating stop...", "Stop updated successfully.",
                        client -> client.updateStop(selectedStop.getId(),
                                form.name(), form.latitude(), form.longitude()));
            }
        });
    }

    private void editSelectedStop() {
        Stop selectedStop = table.getSelectionModel().getSelectedItem();
        if (selectedStop == null) {
            showError("No Stop Selected", "Please select a stop to edit.");
            return;
        }
        showStopDialog(selectedStop);
    }

    private void deleteSelectedStop() {
        Stop selectedStop = table.getSelectionModel().getSelectedItem();
        if (selectedStop == null) {
            showError("No Stop Selected", "Please select a stop to delete.");
            return;
        }

        if (AdminUiDialogs.confirmDelete("Delete Stop", "Delete stop " + selectedStop.getName() + "?")) {
            runMutation("Deleting stop...", "Stop deleted successfully.",
                    client -> client.deleteStop(selectedStop.getId()));
        }
    }

    private record StopForm(String name, double latitude, double longitude) { }
}
