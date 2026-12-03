package com.unishuttle.client.screens;

import com.unishuttle.client.connection.AdminDataService;
import com.unishuttle.model.Route;
import com.unishuttle.model.Stop;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Consumer;

final class RouteManagementView extends AdminManagementView {

    private final TableView<Route> table = new TableView<>();
    private final ObservableList<Stop> stops;

    RouteManagementView(
            AdminDataService service,
            ObservableList<Route> routes,
            ObservableList<Stop> stops,
            Consumer<AdminDataService.DashboardData> onDataLoaded,
            Consumer<String> onStatusChanged,
            Consumer<Exception> onFailure) {

        super(service, onDataLoaded, onStatusChanged, onFailure);
        this.stops = stops;
        configureTable(routes);

        Button addButton = new Button("Add");
        Button editButton = new Button("Edit");
        Button deleteButton = new Button("Delete");
        addButton.setOnAction(event -> showRouteDialog(null));
        editButton.setOnAction(event -> editSelectedRoute());
        deleteButton.setOnAction(event -> deleteSelectedRoute());

        getChildren().addAll(table, new HBox(10, addButton, editButton, deleteButton));
        VBox.setVgrow(table, Priority.ALWAYS);
    }

    private void configureTable(ObservableList<Route> routes) {
        TableColumn<Route, Integer> idColumn = new TableColumn<>("ID");
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        TableColumn<Route, String> nameColumn = new TableColumn<>("Name");
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));

        table.getColumns().addAll(idColumn, nameColumn);
        table.setItems(routes);
        table.setPlaceholder(new Label("No routes available."));
    }

    private void showRouteDialog(Route selectedRoute) {
        if (stops.isEmpty()) {
            showError("No Stops Available", "Please add stops before creating a route.");
            return;
        }

        boolean adding = selectedRoute == null;
        Dialog<RouteForm> dialog = new Dialog<>();
        dialog.setTitle(adding ? "Add Route" : "Edit Route");
        dialog.setHeaderText(adding
                ? "Enter route details and select stops"
                : "Update route details and stop selection");

        ButtonType saveType = new ButtonType(adding ? "Add" : "Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        TextField nameField = new TextField(adding ? "" : selectedRoute.getName());
        nameField.setPromptText("Campus Loop");
        ListView<Stop> stopList = createStopSelectionList();

        if (!adding) {
            for (Stop availableStop : stops) {
                boolean belongsToRoute = selectedRoute.getStops().stream()
                        .anyMatch(routeStop -> routeStop.getId() == availableStop.getId());
                if (belongsToRoute) {
                    stopList.getSelectionModel().select(availableStop);
                }
            }
        }

        GridPane grid = AdminUiDialogs.createFormGrid();
        grid.add(new Label("Route name:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Select stops:"), 0, 1);
        grid.add(stopList, 1, 1);
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().setPrefWidth(450);

        Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                List<Stop> selectedStops = List.copyOf(stopList.getSelectionModel().getSelectedItems());
                if (selectedStops.isEmpty()) {
                    throw new IllegalArgumentException("Please select at least one stop.");
                }
                new Route(adding ? 0 : selectedRoute.getId(), nameField.getText(), selectedStops);
            } catch (IllegalArgumentException e) {
                showError("Invalid route details", e.getMessage());
                event.consume();
            }
        });

        dialog.setResultConverter(button -> {
            if (button != saveType) {
                return null;
            }
            List<Integer> selectedIds = stopList.getSelectionModel().getSelectedItems().stream()
                    .map(Stop::getId).toList();
            return new RouteForm(nameField.getText().trim(), selectedIds);
        });

        dialog.showAndWait().ifPresent(form -> {
            if (adding) {
                runMutation("Adding route...", "Route added successfully.",
                        client -> client.addRoute(form.name(), form.stopIds()));
            } else {
                runMutation("Updating route...", "Route updated successfully.",
                        client -> client.updateRoute(selectedRoute.getId(), form.name(), form.stopIds()));
            }
        });
    }

    private ListView<Stop> createStopSelectionList() {
        ListView<Stop> stopList = new ListView<>();
        stopList.setItems(stops);
        stopList.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        stopList.setPrefHeight(180);
        stopList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Stop stop, boolean empty) {
                super.updateItem(stop, empty);
                setText(empty || stop == null ? null : stop.getName() + " (ID: " + stop.getId() + ")");
            }
        });
        return stopList;
    }

    private void editSelectedRoute() {
        Route selectedRoute = table.getSelectionModel().getSelectedItem();
        if (selectedRoute == null) {
            showError("No Route Selected", "Please select a route to edit.");
            return;
        }
        showRouteDialog(selectedRoute);
    }

    private void deleteSelectedRoute() {
        Route selectedRoute = table.getSelectionModel().getSelectedItem();
        if (selectedRoute == null) {
            showError("No Route Selected", "Please select a route to delete.");
            return;
        }

        if (AdminUiDialogs.confirmDelete("Delete Route", "Delete route " + selectedRoute.getName() + "?")) {
            runMutation("Deleting route...", "Route deleted successfully.",
                    client -> client.deleteRoute(selectedRoute.getId()));
        }
    }

    private record RouteForm(String name, List<Integer> stopIds) { }
}
