
package com.unishuttle.client.screens;

import com.unishuttle.client.connection.AdminDataService;
import com.unishuttle.model.Bus;
import com.unishuttle.model.Route;
import com.unishuttle.model.Stop;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.WindowEvent;

public class AdminDashboard extends BorderPane {

    private final AdminDataService service = new AdminDataService();

    private final ObservableList<Bus> buses =
            FXCollections.observableArrayList();

    private final ObservableList<Stop> stops =
            FXCollections.observableArrayList();

    private final ObservableList<Route> routes =
            FXCollections.observableArrayList();

    private final Label connectionStatus = new Label("Not connected");

    private boolean closed;

    public AdminDashboard() {
        this(null, null);
    }

    public AdminDashboard(String username, String password) {
        Label heading = new Label("UniShuttle Administration");

        heading.setPadding(new Insets(15, 15, 5, 15));
        connectionStatus.setPadding(new Insets(0, 15, 12, 15));

        setTop(new VBox(2, heading, connectionStatus));
        setCenter(createTabs());

        registerCloseHandler();

        if (username == null || password == null) {
            Platform.runLater(this::showLoginDialog);
        } else {
            connectAndLoad(username, password);
        }
    }

    // Creates the dashboard tabs.
    private TabPane createTabs() {
        TabPane tabs = new TabPane();

        tabs.getTabs().addAll(
                createTab(
                        "Buses",
                        new BusManagementView(
                                service,
                                buses,
                                this::applyDashboardData,
                                this::setStatus,
                                this::handleFailure
                        )
                ),
                createTab(
                        "Stops",
                        new StopManagementView(
                                service,
                                stops,
                                this::applyDashboardData,
                                this::setStatus,
                                this::handleFailure
                        )
                ),
                createTab(
                        "Routes",
                        new RouteManagementView(
                                service,
                                routes,
                                stops,
                                this::applyDashboardData,
                                this::setStatus,
                                this::handleFailure
                        )
                )
        );

        return tabs;
    }

    // Creates a non-closable tab
    private Tab createTab(String title, Node content) {
        Tab tab = new Tab(title, content);
        tab.setClosable(false);
        return tab;
    }

    // Displays the administrator login dialog
    private void showLoginDialog() {
        if (closed) {
            return;
        }

        AdminLoginDialog.show().ifPresentOrElse(credentials -> connectAndLoad(credentials.username(),credentials.password()),() -> setStatus("Login cancelled - not connected"));
    }

    // Connects to the server and loads dashboard data
    private void connectAndLoad(String username, String password) {
        setStatus("Connecting to server...");

        service.connectAndLoad(
                username,
                password,
                data -> {
                    applyDashboardData(data);
                    setStatus("Connected to UniShuttle server");
                },
                this::handleFailure
        );
    }

    // Updates all dashboard tables
    private void applyDashboardData(
            AdminDataService.DashboardData data
    ) {
        buses.setAll(data.buses());
        stops.setAll(data.stops());
        routes.setAll(data.routes());
    }

    // Handles server communication errors
    private void handleFailure(Exception error) {
        setStatus("Server operation failed");

        String message = error.getMessage() == null || error.getMessage().isBlank() ? error.getClass().getSimpleName() : error.getMessage();

        AdminUiDialogs.showError(
                "UniShuttle server error",
                message
        );
    }

    // Updates the connection status
    private void setStatus(String message) {
        connectionStatus.setText(message);
    }

    // Registers cleanup when the dashboard window closes
    private void registerCloseHandler() {
        sceneProperty().addListener(
                (observable, oldScene, newScene) -> {
                    if (newScene == null) {
                        return;
                    }

                    newScene.windowProperty().addListener(
                            (windowObservable, oldWindow, newWindow) -> {
                                if (newWindow != null) {
                                    newWindow.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> close());
                                }
                            }
                    );
                }
        );
    }

    // Closes the connection service
    public void close() {
        if (closed) {
            return;
        }

        closed = true;
        service.close();
    }
}
