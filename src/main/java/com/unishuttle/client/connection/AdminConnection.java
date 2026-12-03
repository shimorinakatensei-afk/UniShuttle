
package com.unishuttle.client.connection;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.StringJoiner;

public class AdminConnection implements AutoCloseable {

    private static final String DEFAULT_HOST = "localhost";
    private static final int DEFAULT_PORT = 5050;
    private static final int CONNECTION_TIMEOUT = 5000;
    private static final int READ_TIMEOUT = 10000;

    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;

    // Establishes a connection using the default server address.
    public synchronized void connect() throws IOException {
        connect(DEFAULT_HOST, DEFAULT_PORT);
    }

    // Establishes a connection using a custom address.
    public synchronized void connect(String host, int port) throws IOException {
        if (isConnected()) {
            throw new IllegalStateException("Already connected to the server.");
        }

        Socket newSocket = new Socket();

        try {
            newSocket.connect(
                new InetSocketAddress(host, port),
                CONNECTION_TIMEOUT
            );

            newSocket.setSoTimeout(READ_TIMEOUT);

            BufferedReader newReader = new BufferedReader(
                new InputStreamReader(
                    newSocket.getInputStream(),
                    StandardCharsets.UTF_8
                )
            );

            PrintWriter newWriter = new PrintWriter(
                newSocket.getOutputStream(),
                true,
                StandardCharsets.UTF_8
            );

            socket = newSocket;
            reader = newReader;
            writer = newWriter;

        } catch (IOException e) {
            newSocket.close();
            throw e;
        }
    }

    // Checks whether the TCP connection is active.
    public synchronized boolean isConnected() {
        return socket != null
            && socket.isConnected()
            && !socket.isClosed();
    }

    // Authenticates an administrator.
    public synchronized String login(String username, String password)
            throws IOException {

        validateText(username, "Username");
        validateText(password, "Password");

        String response = sendSingle(
            "LOGIN;" + username + ";" + password
        );

        String[] parts = response.split(";", -1);

        if (parts.length < 2 || !parts[0].equals("OK")) {
            throw new IOException("Invalid login response: " + response);
        }

        if (!parts[1].equals("ADMIN")) {
            throw new IOException("Administrator access is required.");
        }

        return parts[1];
    }

    // Retrieves all buses.
    public synchronized List<String> getBuses() throws IOException {
        return sendList("BUSES");
    }

    // Retrieves all stops, including stops not assigned to a route.
    public synchronized List<String> getAllStops() throws IOException {
        return sendList("ALL_STOPS");
    }

    // Retrieves routes in the format required by the admin dashboard.
    public synchronized List<String> getAdminRoutes() throws IOException {
        return sendList("ADMIN_ROUTES");
    }

    // Adds a bus.
    public synchronized String addBus(String plate, int capacity)
            throws IOException {

        validateText(plate, "Bus plate");

        if (capacity <= 0) {
            throw new IllegalArgumentException(
                "Capacity must be greater than zero."
            );
        }

        return sendSingle("ADD_BUS;" + plate + ";" + capacity);
    }

    // Updates an existing bus.
    public synchronized String updateBus(int id, String plate, int capacity)
            throws IOException {

        validatePositiveId(id);
        validateText(plate, "Bus plate");

        if (capacity <= 0) {
            throw new IllegalArgumentException(
                "Capacity must be greater than zero."
            );
        }

        return sendSingle(
            "UPDATE_BUS;" + id + ";" + plate + ";" + capacity
        );
    }

    // Deletes a bus.
    public synchronized String deleteBus(int id) throws IOException {
        validatePositiveId(id);
        return sendSingle("DEL_BUS;" + id);
    }

    // Adds a stop without assigning it to a route.
    public synchronized String addStop(
            String name,
            double latitude,
            double longitude) throws IOException {

        validateText(name, "Stop name");
        validateCoordinates(latitude, longitude);

        return sendSingle(
            "ADD_STOP;" + name + ";" + latitude + ";" + longitude
        );
    }

    // Updates an existing stop.
    public synchronized String updateStop(
            int id,
            String name,
            double latitude,
            double longitude) throws IOException {

        validatePositiveId(id);
        validateText(name, "Stop name");
        validateCoordinates(latitude, longitude);

        return sendSingle(
            "UPDATE_STOP;" + id + ";" + name + ";"
                + latitude + ";" + longitude
        );
    }

    // Deletes a stop.
    public synchronized String deleteStop(int id) throws IOException {
        validatePositiveId(id);
        return sendSingle("DEL_STOP;" + id);
    }

    // Adds a route using existing stop IDs.
    public synchronized String addRoute(
            String name,
            Collection<Integer> stopIds) throws IOException {

        validateText(name, "Route name");

        String stops = formatStopIds(stopIds);

        return sendSingle("ADD_ROUTE;" + name + ";" + stops);
    }

    // Updates an existing route.
    public synchronized String updateRoute(
            int id,
            String name,
            Collection<Integer> stopIds) throws IOException {

        validatePositiveId(id);
        validateText(name, "Route name");

        String stops = formatStopIds(stopIds);

        return sendSingle(
            "UPDATE_ROUTE;" + id + ";" + name + ";" + stops
        );
    }

    // Deletes a route.
    public synchronized String deleteRoute(int id) throws IOException {
        validatePositiveId(id);
        return sendSingle("DEL_ROUTE;" + id);
    }

    // Sends a command that expects exactly one response.
    private String sendSingle(String command) throws IOException {
        sendCommand(command);

        String response = readUsefulLine();

        if (response.startsWith("ERR;")) {
            throw new IOException(response.substring(4));
        }

        return response;
    }

    // Sends a command that expects multiple response lines ending with END.
    private List<String> sendList(String command) throws IOException {
        sendCommand(command);

        List<String> responses = new ArrayList<>();

        while (true) {
            String response = readUsefulLine();

            if (response.equals("END")) {
                return List.copyOf(responses);
            }

            if (response.startsWith("ERR;")) {
                throw new IOException(response.substring(4));
            }

            responses.add(response);
        }
    }

    // Sends a command to the server.
    private void sendCommand(String command) throws IOException {
        if (!isConnected()) {
            throw new IOException("Not connected to the server.");
        }

        writer.println(command);

        if (writer.checkError()) {
            throw new IOException("Failed to send command to the server.");
        }
    }

    // Reads a response while ignoring asynchronous position notifications.
    private String readUsefulLine() throws IOException {
        while (true) {
            String line = reader.readLine();

            if (line == null) {
                throw new IOException("Server disconnected.");
            }

            if (line.startsWith("POS;") || line.startsWith("OFFLINE;")) {
                continue;
            }

            return line;
        }
    }

    // Converts stop IDs into the protocol format.
    private String formatStopIds(Collection<Integer> stopIds) {
        if (stopIds == null || stopIds.isEmpty()) {
            throw new IllegalArgumentException(
                "A route must contain at least one stop."
            );
        }

        StringJoiner joiner = new StringJoiner(",");

        for (Integer id : stopIds) {
            if (id == null) {
                throw new IllegalArgumentException(
                    "Stop IDs cannot contain null values."
                );
            }

            validatePositiveId(id);
            joiner.add(id.toString());
        }

        return joiner.toString();
    }

    // Validates text fields used in the TCP protocol.
    private void validateText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                fieldName + " cannot be empty."
            );
        }

        if (value.contains(";") || value.contains("\n")
                || value.contains("\r")) {
            throw new IllegalArgumentException(
                fieldName + " contains an invalid character."
            );
        }
    }

    private void validatePositiveId(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException(
                "ID must be greater than zero."
            );
        }
    }

    private void validateCoordinates(double latitude, double longitude) {
        if (!Double.isFinite(latitude) || !Double.isFinite(longitude)
                || latitude < -90 || latitude > 90
                || longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException(
                "Invalid geographical coordinates."
            );
        }
    }

    // Closes the TCP connection.
    @Override
    public synchronized void close() throws IOException {
        if (socket != null) {
            socket.close();
        }

        socket = null;
        reader = null;
        writer = null;
    }
}
