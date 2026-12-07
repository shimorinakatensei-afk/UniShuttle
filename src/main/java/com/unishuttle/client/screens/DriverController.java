package com.unishuttle.client.screens;

import com.unishuttle.client.ClientMain;
import com.unishuttle.client.Connection;
import com.unishuttle.client.ServerData;
import com.unishuttle.client.Simulator;
import com.unishuttle.model.Bus;
import com.unishuttle.model.Route;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class DriverController implements Simulator.StatusListener {

    @FXML
    private ComboBox<String> busBox;

    @FXML
    private ComboBox<String> routeBox;

    @FXML
    private Button startButton;

    @FXML
    private Button stopButton;

    @FXML
    private Label statusLabel;

    // The combo boxes show text; these lists hold the matching objects
    // at the same index
    private final List<Bus> buses = new ArrayList<>();
    private final List<Route> routes = new ArrayList<>();

    private Simulator simulator;

    // JavaFX calls this after the fx:id fields are filled in
    @FXML
    private void initialize() {
        startButton.setDisable(true);
        stopButton.setDisable(true);
        statusLabel.setText("Loading buses and routes...");

        Thread loader = new Thread(this::loadData, "driver-load");
        loader.setDaemon(true);
        loader.start();
    }

    // Runs on the loader thread
    private void loadData() {
        try {
            Connection connection = ClientMain.getConnection();
            List<Bus> loadedBuses = ServerData.loadBuses(connection);
            List<Route> loadedRoutes = ServerData.loadRoutes(connection);

            Platform.runLater(() -> showData(loadedBuses, loadedRoutes));

        } catch (IOException e) {
            Platform.runLater(() -> statusLabel.setText("Could not load data: " + e.getMessage()));
        }
    }

    private void showData(List<Bus> loadedBuses, List<Route> loadedRoutes) {
        buses.addAll(loadedBuses);
        routes.addAll(loadedRoutes);

        for (Bus bus : buses) {
            busBox.getItems().add("Bus " + bus.getId() + " (" + bus.getPlate() + ")");
        }
        for (Route route : routes) {
            routeBox.getItems().add(route.getName() + " - " + route.getStops().size() + " stops");
        }

        if (buses.isEmpty() || routes.isEmpty()) {
            statusLabel.setText("There are no buses or routes yet. Ask an admin to add them.");
            return;
        }

        busBox.getSelectionModel().selectFirst();
        routeBox.getSelectionModel().selectFirst();
        startButton.setDisable(false);
        statusLabel.setText("Choose a bus and a route, then press Start trip.");
    }

    @FXML
    private void onStart() {
        int busIndex = busBox.getSelectionModel().getSelectedIndex();
        int routeIndex = routeBox.getSelectionModel().getSelectedIndex();

        if (busIndex < 0 || routeIndex < 0) {
            statusLabel.setText("Please choose a bus and a route.");
            return;
        }

        Route route = routes.get(routeIndex);
        if (route.getStops().size() < 2) {
            statusLabel.setText("This route needs at least two stops.");
            return;
        }

        simulator = new Simulator(ClientMain.getConnection(),
                buses.get(busIndex).getId(), route.getStops(), this);
        simulator.start();

        setTripRunning(true);
    }

    @FXML
    private void onStop() {
        if (simulator != null) {
            simulator.stopSimulation();
            simulator = null;
        }

        setTripRunning(false);
    }

    // While a trip runs, the driver cannot change bus or route
    private void setTripRunning(boolean running) {
        startButton.setDisable(running);
        stopButton.setDisable(!running);
        busBox.setDisable(running);
        routeBox.setDisable(running);
    }

    // Called by the Simulator thread, so we switch to the JavaFX thread
    @Override
    public void onStatus(String message) {
        Platform.runLater(() -> statusLabel.setText(message));
    }
}