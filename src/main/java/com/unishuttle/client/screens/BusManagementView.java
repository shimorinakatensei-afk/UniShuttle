package com.unishuttle.client.screens;

import com.unishuttle.client.connection.AdminDataService;
import com.unishuttle.model.Bus;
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

final class BusManagementView extends AdminManagementView {

    private final TableView<Bus> table = new TableView<>();
    BusManagementView(
            AdminDataService service,
            ObservableList<Bus> buses,
            Consumer<AdminDataService.DashboardData> onDataLoaded,
            Consumer<String> onStatusChanged,
            Consumer<Exception> onFailure) {

        super(service, onDataLoaded, onStatusChanged, onFailure);
        configureTable(buses);

        Button addButton = new Button("Add");
        Button editButton = new Button("Edit");
        Button deleteButton = new Button("Delete");
        addButton.setOnAction(event -> showBusDialog(null));
        editButton.setOnAction(event -> editSelectedBus());
        deleteButton.setOnAction(event -> deleteSelectedBus());

        getChildren().addAll(table, new HBox(10, addButton, editButton, deleteButton));
        VBox.setVgrow(table, Priority.ALWAYS);
    }

    private void configureTable(ObservableList<Bus> buses) {
        TableColumn<Bus, Integer> idColumn = new TableColumn<>("ID");
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        TableColumn<Bus, String> plateColumn = new TableColumn<>("Plate");
        plateColumn.setCellValueFactory(new PropertyValueFactory<>("plate"));
        TableColumn<Bus, Integer> capacityColumn = new TableColumn<>("Capacity");
        capacityColumn.setCellValueFactory(new PropertyValueFactory<>("capacity"));

        table.getColumns().addAll(idColumn, plateColumn, capacityColumn);
        table.setItems(buses);
        table.setPlaceholder(new Label("No buses available."));
    }

    private void showBusDialog(Bus selectedBus) {
        boolean adding = selectedBus == null;
        Dialog<BusForm> dialog = new Dialog<>();
        dialog.setTitle(adding ? "Add Bus" : "Edit Bus");
        dialog.setHeaderText(adding ? "Enter the new bus details" : "Update bus details");

        ButtonType saveType = new ButtonType(adding ? "Add" : "Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        TextField plateField = new TextField(adding ? "" : selectedBus.getPlate());
        plateField.setPromptText("01 A 001 AA");
        TextField capacityField = new TextField(adding ? "" : String.valueOf(selectedBus.getCapacity()));
        capacityField.setPromptText("30");

        GridPane grid = AdminUiDialogs.createFormGrid();
        grid.add(new Label("Bus plate:"), 0, 0);
        grid.add(plateField, 1, 0);
        grid.add(new Label("Capacity:"), 0, 1);
        grid.add(capacityField, 1, 1);
        dialog.getDialogPane().setContent(grid);

        Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                if (capacityField.getText().isBlank()) {
                    throw new IllegalArgumentException("Capacity is required.");
                }
                int capacity = Integer.parseInt(capacityField.getText().trim());
                new Bus(adding ? 0 : selectedBus.getId(), plateField.getText(), capacity);
            } catch (NumberFormatException e) {
                showError("Invalid capacity", "Capacity must be a whole number.");
                event.consume();
            } catch (IllegalArgumentException e) {
                showError("Invalid bus details", e.getMessage());
                event.consume();
            }
        });

        dialog.setResultConverter(button -> {
            if (button != saveType) {
                return null;
            }
            return new BusForm(plateField.getText().trim(), Integer.parseInt(capacityField.getText().trim()));
        });

        dialog.showAndWait().ifPresent(form -> {
            if (adding) {
                runMutation("Adding bus...", "Bus added successfully.",
                        client -> client.addBus(form.plate(), form.capacity()));
            } else {
                runMutation("Updating bus...", "Bus updated successfully.",
                        client -> client.updateBus(selectedBus.getId(), form.plate(), form.capacity()));
            }
        });
    }

    private void editSelectedBus() {
        Bus selectedBus = table.getSelectionModel().getSelectedItem();
        if (selectedBus == null) {
            showError("No Bus Selected", "Please select a bus to edit.");
            return;
        }
        showBusDialog(selectedBus);
    }

    private void deleteSelectedBus() {
        Bus selectedBus = table.getSelectionModel().getSelectedItem();
        if (selectedBus == null) {
            showError("No Bus Selected", "Please select a bus to delete.");
            return;
        }

        if (AdminUiDialogs.confirmDelete("Delete Bus", "Delete bus " + selectedBus.getPlate() + "?")) {
            runMutation("Deleting bus...", "Bus deleted successfully.",
                    client -> client.deleteBus(selectedBus.getId()));
        }
    }

    private record BusForm(String plate, int capacity) { }

}
