package com.unishuttle.server;

import com.unishuttle.server.db.Database;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

// Main server class
public class ServerMain {

    // Server port
    private static final int PORT = 5050;

    // Shared state for all connected clients
    private final ServerState serverState = new ServerState();

    // Handles multiple clients simultaneously
    private final ExecutorService clientPool =
            Executors.newCachedThreadPool();

    // Checks bus activity in the background
    private final ScheduledExecutorService offlineChecker =
            Executors.newSingleThreadScheduledExecutor();

    // Start the server
    public void start() throws IOException, SQLException {

        // Initialize the database
        Database.getInstance().initialize();

        System.out.println("Database initialized successfully.");

        // Start checking for offline buses every second
        offlineChecker.scheduleAtFixedRate(() -> {

            try {

                // Find buses that have newly become offline
                for (int busId : serverState.findNewlyOfflineBuses()) {

                    String message = "OFFLINE;" + busId;

                    // Notify all connected clients
                    serverState.broadcast(message);

                    System.out.println(
                            "Bus " + busId + " is offline."
                    );
                }

            } catch (Exception e) {

                System.err.println(
                        "Offline check failed: " + e.getMessage()
                );
            }

        }, 1, 1, TimeUnit.SECONDS);

        // Start listening for client connections
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {

            System.out.println(
                    "UniShuttle server is listening on port " + PORT
            );

            while (!serverSocket.isClosed()) {

                // Wait for a new client
                Socket clientSocket = serverSocket.accept();

                System.out.println(
                        "New client connected: "
                                + clientSocket.getInetAddress()
                );

                // Give the client access to the shared ServerState
                ClientHandler clientHandler =
                        new ClientHandler(clientSocket, serverState);

                // Handle the client in a separate thread
                clientPool.submit(clientHandler);
            }

        } finally {

            // Stop background offline checking
            offlineChecker.shutdownNow();

            // Stop accepting new client tasks
            clientPool.shutdown();

            // Close the database connection
            Database.getInstance().close();

            System.out.println("UniShuttle server stopped.");
        }
    }

    // Application entry point
    public static void main(String[] args)
            throws IOException, SQLException {

        ServerMain server = new ServerMain();

        server.start();
    }
}