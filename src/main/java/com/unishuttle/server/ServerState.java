package com.unishuttle.server;

import com.unishuttle.model.BusPosition;

import java.util.Set;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// Manages connected clients and latest bus position
public class ServerState {

    // List of connected clients
    private final List<ClientHandler> clients = Collections.synchronizedList(new ArrayList<>());

    // Latest position of each bus
    private final ConcurrentHashMap<Integer, BusPosition> latestPositions = new ConcurrentHashMap<>();

    // Tracks buses that have already been marked offline
    private final Set<Integer> offlineBuses = ConcurrentHashMap.newKeySet();


    // Register a new client
    public void addClient(ClientHandler client) {
        clients.add(client);
    }

    // Remove a disconnected client
    public void removeClient(ClientHandler client) {
        clients.remove(client);
    }

    // Get a safe snapshot of connected clients
    public List<ClientHandler> getClientsSnapshot() {

        synchronized (clients) {
            return new ArrayList<>(clients);
        }
    }

    // Update the latest position of a bus
    public synchronized void updatePosition(BusPosition position) {

        // Store the latest position
        latestPositions.put(position.getBusId(), position);

        // A new position means the bus is online again
        offlineBuses.remove(position.getBusId());
    }

    // Retrieve the latest position of a specific bus
    public BusPosition getPosition(int busId) {
        return latestPositions.get(busId);
    }

    // Retrieve all latest bus positions
    public Map<Integer, BusPosition> getAllPositions() {
        return Map.copyOf(latestPositions);
    }

    // Remove a bus position
    public void removePosition(int busId) {
        latestPositions.remove(busId);
    }

    // Broadcast a message to all connected clients
    public void broadcast(String message) {

        for (ClientHandler client : getClientsSnapshot()) {
            client.sendMessage(message);
        }
    }

    // Find buses that have newly become offline
    public synchronized List<Integer> findNewlyOfflineBuses() {

        List<Integer> newlyOfflineBuses = new ArrayList<>();

        latestPositions.forEach((busId, position) -> {

            if (position.isOffline() && offlineBuses.add(busId)) {
                newlyOfflineBuses.add(busId);
            }
        });

        return newlyOfflineBuses;
    }
}