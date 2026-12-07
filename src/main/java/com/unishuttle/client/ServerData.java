package com.unishuttle.client;

import com.unishuttle.exception.InvalidCommandException;
import com.unishuttle.exception.LoginException;
import com.unishuttle.model.Bus;
import com.unishuttle.model.Route;
import com.unishuttle.model.Stop;
import com.unishuttle.util.Protocol;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Asks the server for data and turns its text replies into model objects.
 *
 * Every method here waits for the network, so call them on a background thread,
 * never on the JavaFX thread.
 */
public final class ServerData {

    private ServerData() {
        // Only static methods: no objects of this class
    }

    // ---------- Requests ----------

    /** Sends LOGIN;user;pass and returns the role (STUDENT, DRIVER or ADMIN). */
    public static String login(Connection connection, String username, String password)
            throws IOException, LoginException {
        String reply = connection.request(Protocol.LOGIN + ";" + username + ";" + password);
        return parseLoginReply(reply);
    }

    /** Sends BUSES and returns every bus. */
    public static List<Bus> loadBuses(Connection connection) throws IOException {
        List<Bus> buses = new ArrayList<>();
        for (String line : connection.requestList(Protocol.BUSES)) {
            buses.add(parseBus(line));
        }
        return buses;
    }

    /**
     * Sends ROUTES, then STOPS;routeId for each route, so every Route comes back
     * with its real stops (names and ids), not just coordinates.
     */
    public static List<Route> loadRoutes(Connection connection) throws IOException {
        List<Route> routes = new ArrayList<>();
        for (String routeLine : connection.requestList(Protocol.ROUTES)) {
            String[] parts = split(routeLine, "ROUTE", 4);
            int routeId = parseInt(parts[1], routeLine);
            String name = parts[2];

            List<Stop> stops = new ArrayList<>();
            for (String stopLine : connection.requestList(Protocol.STOPS + ";" + routeId)) {
                stops.add(parseStop(stopLine));
            }
            routes.add(newRoute(routeId, name, stops, routeLine));
        }
        return routes;
    }

    // ---------- Parsing (package-private and static so they can be unit-tested) ----------

    /** "OK;DRIVER" -> "DRIVER"; "ERR;message" -> LoginException(message). */
    static String parseLoginReply(String reply) throws IOException, LoginException {
        if (reply.startsWith("OK;")) {
            return reply.substring(3).trim().toUpperCase();
        }
        if (reply.startsWith("ERR;")) {
            throw new LoginException(reply.substring(4));
        }
        throw new IOException("Unexpected reply to LOGIN: " + reply);
    }

    /** "BUS;id;plate;capacity" -> Bus */
    static Bus parseBus(String line) throws IOException {
        String[] parts = split(line, "BUS", 4);
        try {
            return new Bus(parseInt(parts[1], line), parts[2], parseInt(parts[3], line));
        } catch (IllegalArgumentException e) {
            throw new IOException("Bad BUS line: " + line, e);
        }
    }

    /** "STOP;id;name;lat;lon" -> Stop */
    static Stop parseStop(String line) throws IOException {
        String[] parts = split(line, "STOP", 5);
        try {
            return new Stop(parseInt(parts[1], line), parts[2],
                    Double.parseDouble(parts[3]), Double.parseDouble(parts[4]));
        } catch (IllegalArgumentException e) {   // NumberFormatException is one too
            throw new IOException("Bad STOP line: " + line, e);
        }
    }

    // ---------- Helpers ----------

    /** Splits a line with Protocol.parse and checks its name and number of fields. */
    private static String[] split(String line, String expectedName, int fieldCount)
            throws IOException {
        try {
            String[] parts = Protocol.parse(line);
            Protocol.requireFieldCount(parts, fieldCount);
            if (!parts[0].equals(expectedName)) {
                throw new IOException("Expected " + expectedName + " but got: " + line);
            }
            return parts;
        } catch (InvalidCommandException e) {
            throw new IOException("Bad line from server: " + line, e);
        }
    }

    private static int parseInt(String value, String line) throws IOException {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new IOException("Bad number in line: " + line, e);
        }
    }

    private static Route newRoute(int id, String name, List<Stop> stops, String line)
            throws IOException {
        try {
            return new Route(id, name, stops);
        } catch (IllegalArgumentException e) {
            throw new IOException("Bad ROUTE line: " + line, e);
        }
    }
}
