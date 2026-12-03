package com.unishuttle.client.connection;

import com.unishuttle.model.Bus;
import com.unishuttle.model.Route;
import com.unishuttle.model.Stop;
import javafx.application.Platform;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Consumer;

/**
 * Coordinates administrator network operations away from the JavaFX thread.
 * It also converts the server's text protocol responses into model objects.
 */
public final class AdminDataService implements AutoCloseable {

    private final AdminConnection connection = new AdminConnection();
    private final ExecutorService networkExecutor = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "unishuttle-admin-network");
        thread.setDaemon(true);
        return thread;
    });

    private volatile boolean authenticated;
    private volatile boolean closed;

    public void connectAndLoad(
            String username,
            String password,
            Consumer<DashboardData> onSuccess,
            Consumer<Exception> onFailure) {

        submit(() -> {
            authenticated = false;

            if (connection.isConnected()) {
                connection.close();
            }

            try {
                connection.connect();
                connection.login(username, password);
                DashboardData data = loadDashboardData();
                authenticated = true;
                return data;
            } catch (Exception e) {
                closeConnectionQuietly();
                throw e;
            }
        }, onSuccess, onFailure);
    }

    public void runMutation(
            String progressMessage,
            String successMessage,
            Mutation mutation,
            Consumer<DashboardData> onDataLoaded,
            Consumer<String> onStatusChanged,
            Consumer<Exception> onFailure) {

        if (closed) {
            return;
        }

        onStatusChanged.accept(progressMessage);

        if (!authenticated) {
            Platform.runLater(() -> onFailure.accept(
                    new IOException("Log in to the UniShuttle server before managing records.")));
            return;
        }

        submit(() -> {
            mutation.execute(connection);
            return loadDashboardData();
        }, data -> {
            onDataLoaded.accept(data);
            onStatusChanged.accept(successMessage);
        }, error -> {
            onStatusChanged.accept("Server operation failed");
            onFailure.accept(error);
        });
    }

    private DashboardData loadDashboardData() throws IOException {
        List<Bus> buses = new ArrayList<>();
        for (String row : connection.getBuses()) {
            buses.add(parseBus(row));
        }

        List<Stop> stops = new ArrayList<>();
        Map<Integer, Stop> stopsById = new HashMap<>();
        for (String row : connection.getAllStops()) {
            Stop stop = parseStop(row);
            stops.add(stop);
            stopsById.put(stop.getId(), stop);
        }

        List<Route> routes = new ArrayList<>();
        for (String row : connection.getAdminRoutes()) {
            routes.add(parseRoute(row, stopsById));
        }

        return new DashboardData(buses, stops, routes);
    }

    private Bus parseBus(String row) throws IOException {
        String[] fields = row.split(";", -1);
        if (fields.length != 4 || !fields[0].equals("BUS")) {
            throw new IOException("Invalid bus response from server: " + row);
        }

        try {
            return new Bus(Integer.parseInt(fields[1]), fields[2], Integer.parseInt(fields[3]));
        } catch (IllegalArgumentException e) {
            throw new IOException("Could not read bus data: " + row, e);
        }
    }

    private Stop parseStop(String row) throws IOException {
        String[] fields = row.split(";", -1);
        if (fields.length != 5 || !fields[0].equals("STOP")) {
            throw new IOException("Invalid stop response from server: " + row);
        }

        try {
            int id = Integer.parseInt(fields[1]);
            double latitude = Double.parseDouble(fields[3]);
            double longitude = Double.parseDouble(fields[4]);
            return new Stop(id, fields[2], latitude, longitude);
        } catch (IllegalArgumentException e) {
            throw new IOException("Could not read stop data: " + row, e);
        }
    }

    private Route parseRoute(String row, Map<Integer, Stop> stopsById) throws IOException {
        String[] fields = row.split(";", -1);
        if (fields.length != 4 || !fields[0].equals("ADMIN_ROUTE")) {
            throw new IOException("Invalid route response from server: " + row);
        }

        try {
            int routeId = Integer.parseInt(fields[1]);
            List<Stop> routeStops = new ArrayList<>();

            if (!fields[3].isBlank()) {
                for (String stopIdText : fields[3].split(",")) {
                    int stopId = Integer.parseInt(stopIdText);
                    Stop stop = stopsById.get(stopId);
                    if (stop == null) {
                        throw new IOException("Route " + routeId
                                + " refers to missing stop ID " + stopId + ".");
                    }
                    routeStops.add(stop);
                }
            }

            return new Route(routeId, fields[2], routeStops);
        } catch (IllegalArgumentException e) {
            throw new IOException("Could not read route data: " + row, e);
        }
    }

    private <T> void submit(
            NetworkTask<T> task,
            Consumer<T> onSuccess,
            Consumer<Exception> onFailure) {

        if (closed) {
            return;
        }

        try {
            networkExecutor.submit(() -> {
                try {
                    T result = task.run();
                    Platform.runLater(() -> {
                        if (!closed) {
                            onSuccess.accept(result);
                        }
                    });
                } catch (Exception e) {
                    Platform.runLater(() -> {
                        if (!closed) {
                            onFailure.accept(e);
                        }
                    });
                }
            });
        } catch (RejectedExecutionException e) {
            if (!closed) {
                Platform.runLater(() -> onFailure.accept(
                        new IOException("The dashboard network service is shutting down.", e)));
            }
        }
    }

    private void closeConnectionQuietly() {
        try {
            connection.close();
        } catch (IOException ignored) {
            // The connection is already unusable.
        }
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }

        closed = true;
        authenticated = false;

        try {
            networkExecutor.submit(this::closeConnectionQuietly);
        } catch (RejectedExecutionException ignored) {
            // The executor is already shutting down.
        }
        networkExecutor.shutdown();
    }

    @FunctionalInterface
    public interface Mutation {
        void execute(AdminConnection connection) throws IOException;
    }

    @FunctionalInterface
    private interface NetworkTask<T> {
        T run() throws Exception;
    }

    public record DashboardData(List<Bus> buses, List<Stop> stops, List<Route> routes) {
        public DashboardData {
            buses = List.copyOf(buses);
            stops = List.copyOf(stops);
            routes = List.copyOf(routes);
        }
    }
}
