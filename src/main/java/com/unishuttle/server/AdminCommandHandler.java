
package com.unishuttle.server;

import com.unishuttle.model.Bus;
import com.unishuttle.model.Route;
import com.unishuttle.model.Stop;
import com.unishuttle.model.User;
import com.unishuttle.server.db.BusDao;
import com.unishuttle.server.db.RouteDao;
import com.unishuttle.server.db.StopDao;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

// Handles administrator operations for buses, stops and routes
public class AdminCommandHandler {

    private final BusDao busDao = new BusDao();
    private final StopDao stopDao = new StopDao();
    private final RouteDao routeDao = new RouteDao();

    // ==================== BUS MANAGEMENT ====================

    // Add a new bus
    public List<String> addBus(User user, String[] parts) throws SQLException {
        requireAdmin(user);

        if (parts.length != 3) {
            throw new IllegalArgumentException("ADD_BUS requires plate and capacity.");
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
            throw new IllegalArgumentException("Bus capacity must be positive.");
        }

        int newBusId = busDao.save(new Bus(0, plate, capacity));

        System.out.println("New bus added: " + plate);

        return List.of("OK;BUS_ADDED;" + newBusId);
    }

    // Update an existing bus
    public List<String> updateBus(User user, String[] parts) throws SQLException {
        requireAdmin(user);

        if (parts.length != 4) {
            throw new IllegalArgumentException("UPDATE_BUS requires bus ID, plate and capacity.");
        }

        int busId = parsePositiveId(parts[1]);
        String plate = parts[2].trim();

        if (plate.isBlank()) {
            throw new IllegalArgumentException("Bus plate cannot be empty.");
        }

        int capacity;

        try {
            capacity = Integer.parseInt(parts[3]);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid bus capacity.");
        }

        if (capacity <= 0) {
            throw new IllegalArgumentException("Bus capacity must be positive.");
        }

        Bus updatedBus = new Bus(busId, plate, capacity);

        if (!busDao.update(updatedBus)) {
            throw new IllegalArgumentException("Bus not found.");
        }

        System.out.println("Bus updated: " + busId);

        return List.of("OK;BUS_UPDATED;" + busId);
    }

    // Delete an existing bus
    public List<String> deleteBus(User user, String[] parts) throws SQLException {
        requireAdmin(user);

        if (parts.length != 2) {
            throw new IllegalArgumentException("DEL_BUS requires a bus ID.");
        }

        int busId = parsePositiveId(parts[1]);

        if (!busDao.delete(busId)) {
            throw new IllegalArgumentException("Bus not found.");
        }

        System.out.println("Bus deleted: " + busId);

        return List.of("OK;BUS_DELETED;" + busId);
    }

    // ==================== STOP MANAGEMENT ====================

    // Retrieve all stops for the administrator
    public List<String> getAllStops(User user) throws SQLException {
        requireAdmin(user);

        List<String> responses = new ArrayList<>();

        for (Stop stop : stopDao.findAll()) {
            responses.add("STOP;" + stop.getId() + ";" + stop.getName() + ";" + stop.getLatitude() + ";" + stop.getLongitude());
        }

        responses.add("END");

        return responses;
    }

    // Add a stop either independently or to an existing route
    public List<String> addStop(User user, String[] parts) throws SQLException {
        requireAdmin(user);

        // Independent stop: ADD_STOP;name;latitude;longitude
        if (parts.length == 4) {
            String name = parts[1].trim();

            if (name.isBlank()) {
                throw new IllegalArgumentException("Stop name cannot be empty.");
            }

            double latitude = parseCoordinate(parts[2], "Latitude");
            double longitude = parseCoordinate(parts[3], "Longitude");

            Stop newStop = new Stop(0, name, latitude, longitude);
            int newStopId = stopDao.save(newStop);

            System.out.println("New independent stop added: " + name);

            return List.of("OK;STOP_ADDED;" + newStopId);
        }

        // Existing format: ADD_STOP;routeId;name;latitude;longitude
        if (parts.length != 5) {
            throw new IllegalArgumentException("ADD_STOP requires name, latitude and longitude, or route ID, name, latitude and longitude.");
        }

        int routeId = parsePositiveId(parts[1]);
        String name = parts[2].trim();

        if (name.isBlank()) {
            throw new IllegalArgumentException("Stop name cannot be empty.");
        }

        double latitude = parseCoordinate(parts[3], "Latitude");
        double longitude = parseCoordinate(parts[4], "Longitude");

        Optional<Route> optionalRoute = routeDao.findById(routeId);

        if (optionalRoute.isEmpty()) {
            throw new IllegalArgumentException("Route not found.");
        }

        Route existingRoute = optionalRoute.get();

        Stop newStop = new Stop(0, name, latitude, longitude);
        int newStopId = stopDao.save(newStop);

        List<Stop> updatedStops = new ArrayList<>(existingRoute.getStops());
        updatedStops.add(new Stop(newStopId, name, latitude, longitude));

        boolean updated = routeDao.update(new Route(routeId, existingRoute.getName(), updatedStops));

        if (!updated) {
            stopDao.delete(newStopId);
            throw new IllegalStateException("Could not update route with the new stop.");
        }

        System.out.println("New stop added to route: " + name);

        return List.of("OK;STOP_ADDED;" + newStopId);
    }

    // Update an existing stop
    public List<String> updateStop(User user, String[] parts) throws SQLException {
        requireAdmin(user);

        if (parts.length != 5) {
            throw new IllegalArgumentException("UPDATE_STOP requires stop ID, name, latitude and longitude.");
        }

        int stopId = parsePositiveId(parts[1]);
        String name = parts[2].trim();

        if (name.isBlank()) {
            throw new IllegalArgumentException("Stop name cannot be empty.");
        }

        double latitude = parseCoordinate(parts[3], "Latitude");
        double longitude = parseCoordinate(parts[4], "Longitude");

        Stop updatedStop = new Stop(stopId, name, latitude, longitude);

        if (!stopDao.update(updatedStop)) {
            throw new IllegalArgumentException("Stop not found.");
        }

        System.out.println("Stop updated: " + stopId);

        return List.of("OK;STOP_UPDATED;" + stopId);
    }

    // Delete an existing stop
    public List<String> deleteStop(User user, String[] parts) throws SQLException {
        requireAdmin(user);

        if (parts.length != 2) {
            throw new IllegalArgumentException("DEL_STOP requires a stop ID.");
        }

        int stopId = parsePositiveId(parts[1]);

        if (!stopDao.delete(stopId)) {
            throw new IllegalArgumentException("Stop not found.");
        }

        System.out.println("Stop deleted: " + stopId);

        return List.of("OK;STOP_DELETED;" + stopId);
    }

    // ==================== ROUTE MANAGEMENT ====================

    // Retrieve routes together with their actual stop IDs
    public List<String> getAdminRoutes(User user) throws SQLException {
        requireAdmin(user);

        List<String> responses = new ArrayList<>();

        for (Route route : routeDao.findAll()) {
            String stopIds = route.getStops().stream()
                    .map(stop -> String.valueOf(stop.getId()))
                    .collect(Collectors.joining(","));

            responses.add("ADMIN_ROUTE;" + route.getId() + ";" + route.getName() + ";" + stopIds);
        }

        responses.add("END");

        return responses;
    }

    // Add a new route using existing stops
    public List<String> addRoute(User user, String[] parts) throws SQLException {
        requireAdmin(user);

        if (parts.length != 3) {
            throw new IllegalArgumentException("ADD_ROUTE requires route name and stop IDs.");
        }

        String routeName = parts[1].trim();

        if (routeName.isBlank()) {
            throw new IllegalArgumentException("Route name cannot be empty.");
        }

        if (parts[2].isBlank()) {
            throw new IllegalArgumentException("A route must contain at least one stop.");
        }

        String[] stopIdValues = parts[2].split(",", -1);

        List<Stop> stops = new ArrayList<>();
        Set<Integer> seenStopIds = new HashSet<>();

        for (String value : stopIdValues) {
            int stopId = parsePositiveId(value.trim());

            if (!seenStopIds.add(stopId)) {
                throw new IllegalArgumentException("Duplicate stop ID: " + stopId);
            }

            Optional<Stop> optionalStop = stopDao.findById(stopId);

            if (optionalStop.isEmpty()) {
                throw new IllegalArgumentException("Stop not found: " + stopId);
            }

            stops.add(optionalStop.get());
        }

        int newRouteId = routeDao.save(new Route(0, routeName, stops));

        System.out.println("New route added: " + routeName);

        return List.of("OK;ROUTE_ADDED;" + newRouteId);
    }

    // Update an existing route
    public List<String> updateRoute(User user, String[] parts) throws SQLException {
        requireAdmin(user);

        if (parts.length != 4) {
            throw new IllegalArgumentException("UPDATE_ROUTE requires route ID, name and stop IDs.");
        }

        int routeId = parsePositiveId(parts[1]);
        String routeName = parts[2].trim();

        if (routeName.isBlank()) {
            throw new IllegalArgumentException("Route name cannot be empty.");
        }

        if (parts[3].isBlank()) {
            throw new IllegalArgumentException("A route must contain at least one stop.");
        }

        String[] stopIdValues = parts[3].split(",", -1);

        List<Stop> stops = new ArrayList<>();
        Set<Integer> seenStopIds = new HashSet<>();

        for (String value : stopIdValues) {
            int stopId = parsePositiveId(value.trim());

            if (!seenStopIds.add(stopId)) {
                throw new IllegalArgumentException("Duplicate stop ID: " + stopId);
            }

            Optional<Stop> optionalStop = stopDao.findById(stopId);

            if (optionalStop.isEmpty()) {
                throw new IllegalArgumentException("Stop not found: " + stopId);
            }

            stops.add(optionalStop.get());
        }

        Route updatedRoute = new Route(routeId, routeName, stops);

        if (!routeDao.update(updatedRoute)) {
            throw new IllegalArgumentException("Route not found.");
        }

        System.out.println("Route updated: " + routeId);

        return List.of("OK;ROUTE_UPDATED;" + routeId);
    }

    // Delete an existing route
    public List<String> deleteRoute(User user, String[] parts) throws SQLException {
        requireAdmin(user);

        if (parts.length != 2) {
            throw new IllegalArgumentException("DEL_ROUTE requires a route ID.");
        }

        int routeId = parsePositiveId(parts[1]);

        if (!routeDao.delete(routeId)) {
            throw new IllegalArgumentException("Route not found.");
        }

        System.out.println("Route deleted: " + routeId);

        return List.of("OK;ROUTE_DELETED;" + routeId);
    }

    // ==================== VALIDATION ====================

    // Check administrator permissions
    private void requireAdmin(User user) {
        if (user == null || !"ADMIN".equalsIgnoreCase(user.getRole())) {
            throw new IllegalStateException("You do not have permission.");
        }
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

    // Validate a finite coordinate
    private double parseCoordinate(String value, String coordinateName) {
        double coordinate;

        try {
            coordinate = Double.parseDouble(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid " + coordinateName.toLowerCase() + ".");
        }

        if (!Double.isFinite(coordinate)) {
            throw new IllegalArgumentException(coordinateName + " must be a finite number.");
        }

        return coordinate;
    }
}
