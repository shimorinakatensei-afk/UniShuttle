package com.unishuttle.server;

import java.util.HashSet;
import java.util.Set;
import com.unishuttle.server.db.StopDao;
import com.unishuttle.model.BusPosition;
import java.time.Instant;
import com.unishuttle.model.Bus;
import com.unishuttle.model.Route;
import com.unishuttle.model.Stop;
import com.unishuttle.model.User;
import com.unishuttle.server.db.BusDao;
import com.unishuttle.server.db.RouteDao;
import com.unishuttle.server.db.UserDao;
import java.sql.SQLException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

// Handles communication with one connected client
public class ClientHandler implements Runnable {

    private final Socket socket;
    private final ServerState serverState;

    private final UserDao userDao = new UserDao();
    private final BusDao busDao = new BusDao();
    private final RouteDao routeDao = new RouteDao();
    private final StopDao stopDao = new StopDao();

    private User authenticatedUser;

    // Allows the server to send messages to this client
    private volatile PrintWriter clientWriter;

    public ClientHandler(Socket socket) {
        this(socket, null);
    }
    public ClientHandler(Socket socket, ServerState serverState) {
        this.socket = socket;
        this.serverState = serverState;
    }

    @Override
    public void run() {

        System.out.println("Client handler started.");

        try (
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(
                                socket.getInputStream(),
                                StandardCharsets.UTF_8
                        )
                );

                PrintWriter writer = new PrintWriter(
                        socket.getOutputStream(),
                        true,
                        StandardCharsets.UTF_8
                )
        ) {

            // Make the writer available to sendMessage()
            this.clientWriter = writer;
            if (serverState != null) {
                serverState.addClient(this);
            }

            String receivedMessage;

            while ((receivedMessage = reader.readLine()) != null) {

                System.out.println("Received: " + receivedMessage);

                try {

                    List<String> responses = processCommand(receivedMessage);

                    // Prevent messages from being mixed together
                    synchronized (writer) {

                        for (String response : responses) {
                            writer.println(response);
                        }

                        if (writer.checkError()) {
                            break;
                        }
                    }

                } catch (Exception e) {

                    String errorMessage = e.getMessage();

                    if (errorMessage == null || errorMessage.isBlank()) {
                        errorMessage = "Request could not be processed.";
                    }

                    errorMessage = errorMessage.replace(";", ",");

                    synchronized (writer) {
                        writer.println("ERR;" + errorMessage);
                    }

                    System.err.println("Command error: " + e.getMessage());
                }
            }

        } catch (IOException e) {

            System.err.println("Client connection error: " + e.getMessage());

        } finally {

            if (serverState != null) {
                 serverState.removeClient(this);
            }
            clientWriter = null;
            authenticatedUser = null;

            try {
                socket.close();
            } catch (IOException e) {
                System.err.println("Could not close client socket.");
            }

            System.out.println("Client disconnected.");
        }
    }


    // Receive and broadcast a driver's bus position
    private List<String> updatePosition(String[] parts) throws SQLException {

        // Only drivers can send bus positions
        requireRole("DRIVER");

        if (parts.length != 4) {
            throw new IllegalArgumentException(
                    "POS requires bus ID, latitude and longitude."
            );
        }

        // Read the bus ID
        int busId = parsePositiveId(parts[1]);

        // Parse coordinates
        double latitude;
        double longitude;

        try {
            latitude = Double.parseDouble(parts[2]);
            longitude = Double.parseDouble(parts[3]);

        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid coordinates.");
        }

        if (!Double.isFinite(latitude) || !Double.isFinite(longitude)) {
            throw new IllegalArgumentException("Coordinates must be finite numbers.");
        }

        // Check whether the bus exists
        if (busDao.findById(busId).isEmpty()) {
            throw new IllegalArgumentException("Bus not found.");
        }

        if (serverState == null) {
            throw new IllegalStateException("Server state is unavailable.");
        }

        // Create a position object with the current timestamp
        BusPosition position = new BusPosition(
                busId,
                latitude,
                longitude,
                Instant.now()
        );

        // Save the latest position in server memory
        serverState.updatePosition(position);

        // Broadcast the position to all connected clients
        serverState.broadcast(
                "POS;"
                        + busId + ";"
                        + latitude + ";"
                        + longitude
        );

        // The driver also receives the broadcast as confirmation
        return List.of();
    }
    // Process commands received from the client
    private List<String> processCommand(String message) throws Exception {

        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Empty command.");
        }

        String[] parts = message.split(";", -1);

        String command = parts[0].trim().toUpperCase();

        switch (command) {

            case "LOGIN":
                return login(parts);

            case "ROUTES":
                return getRoutes();

            case "STOPS":
                return getStops(parts);

            case "BUSES":
                return getBuses();

            case "POS":
                return updatePosition(parts);
            case "ADD_BUS":
                return addBus(parts);
            case "DEL_BUS":
                return deleteBus(parts);
            case "ADD_STOP":
                return addStop(parts);
            case "DEL_STOP":
                return deleteStop(parts);
            case "ADD_ROUTE":
                return addRoute(parts);
            case "DEL_ROUTE":
                return deleteRoute(parts);
            default:
                throw new IllegalArgumentException("Unknown command: " + command);
        }
    }


    // Delete a route (ADMIN only)
    private List<String> deleteRoute(String[] parts) throws SQLException {

        requireRole("ADMIN");

        if (parts.length != 2) {
            throw new IllegalArgumentException(
                    "DEL_ROUTE requires a route ID."
            );
        }

        int routeId = parsePositiveId(parts[1]);

        // Delete the route from the database
        boolean deleted = routeDao.delete(routeId);

        if (!deleted) {
            throw new IllegalArgumentException("Route not found.");
        }

        System.out.println("Route deleted: " + routeId);

        return List.of("OK;ROUTE_DELETED;" + routeId);
    }

    // Add a new route using existing stops (ADMIN only)
    private List<String> addRoute(String[] parts) throws SQLException {

        requireRole("ADMIN");

        if (parts.length != 3) {
            throw new IllegalArgumentException(
                    "ADD_ROUTE requires route name and stop IDs."
            );
        }

        String routeName = parts[1].trim();

        if (routeName.isBlank()) {
            throw new IllegalArgumentException("Route name cannot be empty.");
        }

        if (parts[2].isBlank()) {
            throw new IllegalArgumentException(
                    "A route must contain at least one stop."
            );
        }

        // Read stop IDs in the specified order
        String[] stopIdValues = parts[2].split(",", -1);

        List<Stop> stops = new ArrayList<>();
        Set<Integer> seenStopIds = new HashSet<>();

        for (String value : stopIdValues) {

            int stopId = parsePositiveId(value.trim());

            // Prevent duplicate stops
            if (!seenStopIds.add(stopId)) {
                throw new IllegalArgumentException(
                        "Duplicate stop ID: " + stopId
                );
            }

            // Check that the stop exists
            Optional<Stop> optionalStop = stopDao.findById(stopId);

            if (optionalStop.isEmpty()) {
                throw new IllegalArgumentException(
                        "Stop not found: " + stopId
                );
            }

            stops.add(optionalStop.get());
        }

        // Create the new route
        Route newRoute = new Route(0, routeName, stops);

        // Save route and its stop relationships
        int newRouteId = routeDao.save(newRoute);

        System.out.println("New route added: " + routeName);

        return List.of("OK;ROUTE_ADDED;" + newRouteId);
    }

    // Delete a stop (ADMIN only)
    private List<String> deleteStop(String[] parts) throws SQLException {

        requireRole("ADMIN");

        if (parts.length != 2) {
            throw new IllegalArgumentException(
                    "DEL_STOP requires a stop ID."
            );
        }

        int stopId = parsePositiveId(parts[1]);

        // Delete stop from the database
        // Its route relationships are automatically deleted by H2
        boolean deleted = stopDao.delete(stopId);

        if (!deleted) {
            throw new IllegalArgumentException("Stop not found.");
        }

        System.out.println("Stop deleted: " + stopId);

        return List.of("OK;STOP_DELETED;" + stopId);
    }

    // Add a new stop to an existing route (ADMIN only)
    private List<String> addStop(String[] parts) throws SQLException {

        requireRole("ADMIN");

        if (parts.length != 5) {
            throw new IllegalArgumentException(
                    "ADD_STOP requires route ID, name, latitude and longitude."
            );
        }

        int routeId = parsePositiveId(parts[1]);
        String name = parts[2].trim();

        if (name.isBlank()) {
            throw new IllegalArgumentException("Stop name cannot be empty.");
        }

        double latitude;
        double longitude;

        try {
            latitude = Double.parseDouble(parts[3]);
            longitude = Double.parseDouble(parts[4]);

        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid coordinates.");
        }

        if (!Double.isFinite(latitude) || !Double.isFinite(longitude)) {
            throw new IllegalArgumentException("Coordinates must be finite.");
        }

        // Find the route
        Optional<Route> optionalRoute = routeDao.findById(routeId);

        if (optionalRoute.isEmpty()) {
            throw new IllegalArgumentException("Route not found.");
        }

        Route existingRoute = optionalRoute.get();

        // Create and save the new stop
        Stop newStop = new Stop(0, name, latitude, longitude);

        int newStopId = stopDao.save(newStop);

        // Preserve existing stops and append the new stop
        List<Stop> updatedStops =
                new ArrayList<>(existingRoute.getStops());

        updatedStops.add(
                new Stop(newStopId, name, latitude, longitude)
        );

        // Update the route-stop relationships
        boolean updated = routeDao.update(
                new Route(
                        routeId,
                        existingRoute.getName(),
                        updatedStops
                )
        );

        if (!updated) {
            stopDao.delete(newStopId);
            throw new IllegalStateException(
                    "Could not update route with the new stop."
            );
        }

        System.out.println("New stop added: " + name);

        return List.of("OK;STOP_ADDED;" + newStopId);
    }
    // Add a new bus (ADMIN only)
    private List<String> addBus(String[] parts) throws SQLException {

        requireRole("ADMIN");

        if (parts.length != 3) {
            throw new IllegalArgumentException(
                    "ADD_BUS requires plate and capacity."
            );
        }

        String plate = parts[1].trim();

        if (plate.isBlank()) {
            throw new IllegalArgumentException("Bus plate cannot be empty.");
        }

        int capacity;

        try {
            capacity = Integer.parseInt(parts[2]);

        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid bus capacity.");
        }

        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    "Bus capacity must be positive."
            );
        }

        // ID 0 means this is a new, unsaved bus
        Bus bus = new Bus(0, plate, capacity);

        // Save the bus and retrieve its generated database ID
        int newBusId = busDao.save(bus);

        System.out.println("New bus added: " + plate);

        return List.of("OK;BUS_ADDED;" + newBusId);
    }


    // Delete an existing bus (ADMIN only)
    private List<String> deleteBus(String[] parts) throws SQLException {

        requireRole("ADMIN");

        if (parts.length != 2) {
            throw new IllegalArgumentException("DEL_BUS requires a bus ID.");
        }

        int busId = parsePositiveId(parts[1]);

        boolean deleted = busDao.delete(busId);

        if (!deleted) {
            throw new IllegalArgumentException("Bus not found.");
        }

        System.out.println("Bus deleted: " + busId);

        return List.of("OK;BUS_DELETED;" + busId);
    }

    // Authenticate a user
    private List<String> login(String[] parts) throws Exception {

        if (parts.length != 3) {
            throw new IllegalArgumentException(
                    "LOGIN requires username and password."
            );
        }

        String username = parts[1].trim();
        String password = parts[2];

        Optional<User> optionalUser = userDao.authenticate(username, password);

        if (optionalUser.isEmpty()) {
            throw new IllegalArgumentException("Invalid username or password.");
        }

User user = optionalUser.get();

        authenticatedUser = user;

        System.out.println(
                "Authenticated: " + user.getUsername()
                        + " [" + user.getRole() + "]"
        );

        return List.of("OK;" + user.getRole());
    }

    // Send available routes to the client
    private List<String> getRoutes() throws SQLException {

        requireAuthentication();

        List<String> responses = new ArrayList<>();

        List<Route> routes = routeDao.findAll();

        for (Route route : routes) {

            String coordinates = route.getStops()
                    .stream()
                    .map(stop ->
                            stop.getLatitude() + "," + stop.getLongitude()
                    )
                    .collect(Collectors.joining(" "));

            responses.add(
                    "ROUTE;"
                            + route.getId() + ";"
                            + route.getName() + ";"
                            + coordinates
            );
        }

        responses.add("END");

        return responses;
    }

    // Send stops belonging to a specific route
    private List<String> getStops(String[] parts) throws SQLException {

        requireAuthentication();

        if (parts.length != 2) {
            throw new IllegalArgumentException(
                    "STOPS requires a route ID."
            );
        }

        int routeId = parsePositiveId(parts[1]);

        Optional<Route> optionalRoute = routeDao.findById(routeId);

        if (optionalRoute.isEmpty()) {
            throw new IllegalArgumentException("Route not found.");
        }

        Route route = optionalRoute.get();

        List<String> responses = new ArrayList<>();

        for (Stop stop : route.getStops()) {

            responses.add(
                    "STOP;"
                            + stop.getId() + ";"
                            + stop.getName() + ";"
                            + stop.getLatitude() + ";"
                            + stop.getLongitude()
            );
        }

        responses.add("END");

        return responses;
    }

    // Send available buses to drivers and administrators
    private List<String> getBuses() throws SQLException {

        requireRole("DRIVER", "ADMIN");

        List<String> responses = new ArrayList<>();

        List<Bus> buses = busDao.findAll();

        for (Bus bus : buses) {

            responses.add(
                    "BUS;"
                            + bus.getId() + ";"
                            + bus.getPlate() + ";"
                            + bus.getCapacity()
            );
        }

        responses.add("END");

        return responses;
    }

    // Check whether a user is logged in
    private void requireAuthentication() {

        if (authenticatedUser == null) {
            throw new IllegalStateException("Please log in first.");
        }
    }

    // Check whether the logged-in user has the required role
    private void requireRole(String... allowedRoles) {

        requireAuthentication();

        String userRole = authenticatedUser.getRole();

        for (String role : allowedRoles) {

            if (role.equalsIgnoreCase(userRole)) {
                return;
            }
        }

        throw new IllegalStateException("You do not have permission.");
    }

    // Validate an ID received from the client
    private int parsePositiveId(String value) {

        try {

            int id = Integer.parseInt(value);

            if (id <= 0) {
                throw new IllegalArgumentException("ID must be positive.");
            }

            return id;

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException("Invalid ID.");
        }
    }

    // Send a message to this client from another server thread
    public void sendMessage(String message) {

        PrintWriter writer = clientWriter;

        if (writer == null) {
            return;
        }

        synchronized (writer) {

            writer.println(message);

            if (writer.checkError()) {
                System.err.println("Failed to send message to client.");
            }
        }
    }
}