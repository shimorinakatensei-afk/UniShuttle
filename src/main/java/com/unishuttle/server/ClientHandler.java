
package com.unishuttle.server;

import com.unishuttle.exception.InvalidCommandException;
import com.unishuttle.model.Bus;
import com.unishuttle.model.BusPosition;
import com.unishuttle.model.Route;
import com.unishuttle.model.Stop;
import com.unishuttle.model.User;
import com.unishuttle.server.db.BusDao;
import com.unishuttle.server.db.RouteDao;
import com.unishuttle.server.db.UserDao;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

// Handles communication with one connected client
public class ClientHandler implements Runnable {

    private final Socket socket;
    private final ServerState serverState;

    private final UserDao userDao = new UserDao();
    private final BusDao busDao = new BusDao();
    private final RouteDao routeDao = new RouteDao();
    private final AdminCommandHandler adminCommandHandler = new AdminCommandHandler();

    private User authenticatedUser;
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
                BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                PrintWriter writer = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8)
        ) {
            clientWriter = writer;

            if (serverState != null) {
                serverState.addClient(this);
            }

            String receivedMessage;

            while ((receivedMessage = reader.readLine()) != null) {
                System.out.println("Received: " + receivedMessage);

                try {
                    List<String> responses = processCommand(receivedMessage);

                    synchronized (writer) {
                        for (String response : responses) {
                            writer.println(response);
                        }

                        if (writer.checkError()) {
                            break;
                        }
                    }

                } catch (Exception e) {
                    sendError(writer, e.getMessage());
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

    // Process commands received from the client
    private List<String> processCommand(String message) throws Exception {

        if (message == null || message.isBlank()) {
            throw new InvalidCommandException("Empty command.");
        }

        String[] parts = message.split(";", -1);
        String command = parts[0].trim().toUpperCase(Locale.ROOT);

        try {
            switch (command) {

                case "LOGIN":
                    return login(parts);

                case "ROUTES":
                    return getRoutes();

                case "STOPS":
                    return getStops(parts);

                case "BUSES":
                    return getBuses();

                case "ALL_STOPS":
                    return adminCommandHandler.getAllStops(authenticatedUser);

                case "ADMIN_ROUTES":
                    return adminCommandHandler.getAdminRoutes(authenticatedUser);

                case "POS":
                    return updatePosition(parts);

                case "ADD_BUS":
                    return adminCommandHandler.addBus(authenticatedUser, parts);

                case "UPDATE_BUS":
                    return adminCommandHandler.updateBus(authenticatedUser, parts);

                case "DEL_BUS":
                    return adminCommandHandler.deleteBus(authenticatedUser, parts);

                case "ADD_STOP":
                    return adminCommandHandler.addStop(authenticatedUser, parts);

                case "UPDATE_STOP":
                    return adminCommandHandler.updateStop(authenticatedUser, parts);

                case "DEL_STOP":
                    return adminCommandHandler.deleteStop(authenticatedUser, parts);

                case "ADD_ROUTE":
                    return adminCommandHandler.addRoute(authenticatedUser, parts);

                case "UPDATE_ROUTE":
                    return adminCommandHandler.updateRoute(authenticatedUser, parts);

                case "DEL_ROUTE":
                    return adminCommandHandler.deleteRoute(authenticatedUser, parts);

                default:
                    throw new InvalidCommandException("Unknown command: " + command);
            }

        } catch (IllegalArgumentException e) {
            throw new InvalidCommandException(e.getMessage());
        }
    }

    // Authenticate a user
    private List<String> login(String[] parts) throws SQLException {

        if (parts.length != 3) {
            throw new IllegalArgumentException("LOGIN requires username and password.");
        }

        String username = parts[1].trim();
        String password = parts[2];

        Optional<User> optionalUser = userDao.authenticate(username, password);

        if (optionalUser.isEmpty()) {
            throw new IllegalArgumentException("Invalid username or password.");
        }

        authenticatedUser = optionalUser.get();

        System.out.println("Authenticated: " + authenticatedUser.getUsername() + " [" + authenticatedUser.getRole() + "]");

        return List.of("OK;" + authenticatedUser.getRole());
    }

    // Retrieve all available routes
    private List<String> getRoutes() throws SQLException {

        requireAuthentication();

        List<String> responses = new ArrayList<>();
        List<Route> routes = routeDao.findAll();

        for (Route route : routes) {
            String coordinates = route.getStops().stream()
                    .map(stop -> stop.getLatitude() + "," + stop.getLongitude())
                    .collect(Collectors.joining(" "));

            responses.add("ROUTE;" + route.getId() + ";" + route.getName() + ";" + coordinates);
        }

        responses.add("END");

        return responses;
    }

    // Retrieve stops belonging to a specific route
    private List<String> getStops(String[] parts) throws SQLException {

        requireAuthentication();

        if (parts.length != 2) {
            throw new IllegalArgumentException("STOPS requires a route ID.");
        }

        int routeId = parsePositiveId(parts[1]);
        Optional<Route> optionalRoute = routeDao.findById(routeId);

        if (optionalRoute.isEmpty()) {
            throw new IllegalArgumentException("Route not found.");
        }

        List<String> responses = new ArrayList<>();

        for (Stop stop : optionalRoute.get().getStops()) {
            responses.add("STOP;" + stop.getId() + ";" + stop.getName() + ";" + stop.getLatitude() + ";" + stop.getLongitude());
        }

        responses.add("END");

        return responses;
    }

    // Retrieve buses for drivers and administrators
    private List<String> getBuses() throws SQLException {

        requireRole("DRIVER", "ADMIN");

        List<String> responses = new ArrayList<>();
        List<Bus> buses = busDao.findAll();

        for (Bus bus : buses) {
            responses.add("BUS;" + bus.getId() + ";" + bus.getPlate() + ";" + bus.getCapacity());
        }

        responses.add("END");

        return responses;
    }

    // Process a driver's position update
    private List<String> updatePosition(String[] parts) throws SQLException {

        requireRole("DRIVER");

        if (parts.length != 4) {
            throw new IllegalArgumentException("POS requires bus ID, latitude and longitude.");
        }

        int busId = parsePositiveId(parts[1]);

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

        if (busDao.findById(busId).isEmpty()) {
            throw new IllegalArgumentException("Bus not found.");
        }

        if (serverState == null) {
            throw new IllegalStateException("Server state is unavailable.");
        }

        BusPosition position = new BusPosition(busId, latitude, longitude, Instant.now());

        serverState.updatePosition(position);
        serverState.broadcast("POS;" + busId + ";" + latitude + ";" + longitude);

        return List.of();
    }

    // Check whether a user is logged in
    private void requireAuthentication() {
        if (authenticatedUser == null) {
            throw new IllegalStateException("Please log in first.");
        }
    }

    // Check whether the user has one of the required roles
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

    // Validate a positive database ID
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

    // Send a formatted error response
    private void sendError(PrintWriter writer, String message) {

        if (message == null || message.isBlank()) {
            message = "Request could not be processed.";
        }

        message = message.replace(";", ",");

        synchronized (writer) {
            writer.println("ERR;" + message);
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
