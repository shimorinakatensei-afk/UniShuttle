package com.unishuttle.client.screens;

import com.unishuttle.client.ClientMain;
import com.unishuttle.client.EtaCalculator;
import com.unishuttle.client.MapCanvas;
import com.unishuttle.client.PositionListener;
import com.unishuttle.client.ServerData;
import com.unishuttle.model.BusPosition;
import com.unishuttle.model.Route;
import com.unishuttle.model.Stop;
import com.unishuttle.util.GeoUtils;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;

import java.io.IOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class StudentController implements PositionListener {

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

    @FXML
    private MapCanvas mapCanvas;

    @FXML
    private ComboBox<String> routeBox;

    @FXML
    private ListView<String> etaList;

    @FXML
    private Label statusLabel;

    // Same order as the items in routeBox
    private final List<Route> routes = new ArrayList<>();

    @FXML
    private void initialize() {
        statusLabel.setText("Loading routes...");

        // Observer pattern: from now on the connection tells us about every bus
        ClientMain.getConnection().addListener(this);

        Thread loader = new Thread(this::loadRoutes, "student-load");
        loader.setDaemon(true);
        loader.start();
    }

    // Runs on the loader thread
    private void loadRoutes() {
        try {
            List<Route> loaded = ServerData.loadRoutes(ClientMain.getConnection());
            Platform.runLater(() -> showRoutes(loaded));

        } catch (IOException e) {
            Platform.runLater(() -> statusLabel.setText("Could not load routes: " + e.getMessage()));
        }
    }

    private void showRoutes(List<Route> loaded) {
        routes.addAll(loaded);
        mapCanvas.setRoutes(routes);

        for (Route route : routes) {
            routeBox.getItems().add(route.getName());
        }

        if (!routes.isEmpty()) {
            routeBox.getSelectionModel().selectFirst();
        }

        updateEtas();
        statusLabel.setText("Waiting for buses...");
    }

    // Called when the student picks another route
    @FXML
    private void onRouteChosen() {
        updateEtas();
    }

    // ---------- PositionListener (called on the reader thread) ----------

    @Override
    public void onPosition(BusPosition position) {
        // Only the JavaFX thread may change the screen
        Platform.runLater(() -> {
            mapCanvas.updateBus(position);
            statusLabel.setText("Last update: bus " + position.getBusId()
                    + " at " + TIME.format(position.getUpdatedAt()));
            updateEtas();
        });
    }

    @Override
    public void onOffline(int busId) {
        Platform.runLater(() -> {
            mapCanvas.markOffline(busId);
            statusLabel.setText("Bus " + busId + " is offline (no update for 30 seconds).");
            updateEtas();
        });
    }

    // ---------- Arrival times ----------

    // For every stop of the chosen route: the closest online bus and its ETA
    private void updateEtas() {
        etaList.getItems().clear();

        int index = routeBox.getSelectionModel().getSelectedIndex();
        if (index < 0) {
            return;
        }

        List<BusPosition> onlineBuses = mapCanvas.getOnlineBuses();

        for (Stop stop : routes.get(index).getStops()) {
            BusPosition closest = null;
            double closestKm = Double.MAX_VALUE;

            for (BusPosition bus : onlineBuses) {
                double km = GeoUtils.distance(bus.getLatitude(), bus.getLongitude(),
                        stop.getLatitude(), stop.getLongitude());
                if (km < closestKm) {
                    closestKm = km;
                    closest = bus;
                }
            }

            if (closest == null) {
                etaList.getItems().add(stop.getName() + " - no bus online");
            } else {
                int minutes = EtaCalculator.minutes(closestKm);
                String eta = (minutes == 0) ? "at the stop now" : "about " + minutes + " min";
                etaList.getItems().add(stop.getName() + " - " + eta + " (bus " + closest.getBusId() + ")");
            }
        }
    }
}