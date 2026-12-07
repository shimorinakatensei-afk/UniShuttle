package com.unishuttle.client;

import com.unishuttle.model.BusPosition;
import com.unishuttle.util.Protocol;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

public class Connection implements Runnable {

    // this is how long request() waits for the server's answer before giving up
    private static final int REPLY_TIMEOUT_SECONDS = 5;

    private final Socket socket;
    private final BufferedReader reader;
    private final PrintWriter writer;

    // replies to our own request
    private final BlockingQueue<String> replies = new LinkedBlockingQueue<>();

    // everyone who wants POS and OFFLINE updates
    private final List<PositionListener> listeners = new ArrayList<>();

    // only one request may wait for a reply at a time
    private final Object requestLock = new Object();

    private boolean closed = false;

    // connects to the server and starts the reader thread
    public Connection(String host, int port) throws IOException {
        socket = new Socket(host, port);

        // decorator pattern
        reader = new BufferedReader(new InputStreamReader(
                socket.getInputStream(), StandardCharsets.UTF_8));

        // each line is sent at once
        writer = new PrintWriter(new OutputStreamWriter(
                socket.getOutputStream(), StandardCharsets.UTF_8), true);

        Thread readerThread = new Thread(this, "connection-reader");

        readerThread.setDaemon(true);
        readerThread.start();
    }


    // sends one line and does not wait for an answer this is for POS
    public synchronized void send(String line) throws IOException {
        if (isClosed()) {
            throw new IOException("Connection is closed.");
        }

        writer.println(line);

        if (writer.checkError()) {
            throw new IOException("Could not send to the server.");
        }
    }

    public String request(String command) throws IOException {
        synchronized (requestLock) {
            replies.clear();
            send(command);
            return nextReply();
        }
    }

    public List<String> requestList(String command) throws IOException {
        synchronized (requestLock) {
            replies.clear();
            send(command);

            List<String> lines = new ArrayList<>();
            String line = nextReply();

            while (!line.equals("END")) {
                if (line.startsWith("ERR;")) {
                    throw new IOException(line.substring(4));
                }
                lines.add(line);
                line = nextReply();
            }

            return lines;
        }
    }

    // waits for the next reply from the reader thread
    private String nextReply() throws IOException {
        try {
            String reply = replies.poll(REPLY_TIMEOUT_SECONDS, TimeUnit.SECONDS);

            if (reply == null) {
                throw new IOException("No reply from the server.");
            }

            return reply;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while waiting for the server.");
        }
    }

    @Override
    public void run() {
        try {
            String line;
            // when the server closes the connection
            while ((line = reader.readLine()) != null) {
                handleLine(line);
            }

        } catch (IOException e) {
            if (!isClosed()) {
                System.err.println("Lost connection to server: " + e.getMessage());
            }
        }

        close();
    }

    // cecides where one incoming line goes
    private void handleLine(String line) {
        String[] parts = line.split(";");

        try {
            switch (parts[0]) {
                case Protocol.POS:
                    notifyPosition(parts);
                    break;

                case Protocol.OFFLINE:
                    notifyOffline(parts);
                    break;

                default:
                    // anything else is a reply to one of our requests
                    replies.add(line);
                    break;
            }

        } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
            // a broken line must be skipped
            System.err.println("Ignored bad line from server: " + line);
        }
    }

    private void notifyPosition(String[] parts) {
        int busId = Integer.parseInt(parts[1]);
        double latitude = Double.parseDouble(parts[2]);
        double longitude = Double.parseDouble(parts[3]);

        BusPosition position = new BusPosition(busId, latitude, longitude, Instant.now());

        for (PositionListener listener : copyListeners()) {
            listener.onPosition(position);
        }
    }

    private void notifyOffline(String[] parts) {
        int busId = Integer.parseInt(parts[1]);

        for (PositionListener listener : copyListeners()) {
            listener.onOffline(busId);
        }
    }

    public void addListener(PositionListener listener) {
        synchronized (listeners) {
            listeners.add(listener);
        }
    }

    public void removeListener(PositionListener listener) {
        synchronized (listeners) {
            listeners.remove(listener);
        }
    }

    private List<PositionListener> copyListeners() {
        synchronized (listeners) {
            return new ArrayList<>(listeners);
        }
    }


    public synchronized boolean isClosed() {
        return closed;
    }

    // closing the socket also makes readLine() in the reader thread stop
    public synchronized void close() {
        if (closed) {
            return;
        }
        closed = true;

        try {
            socket.close();
        } catch (IOException e) {
            System.err.println("Could not close the connection.");
        }
    }
}