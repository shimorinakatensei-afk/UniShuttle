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

// The client's single connection to the server.
//
// Two threads use this class:
//  - The reader thread (run() below) is the ONLY thread that reads from the
//    socket. POS and OFFLINE lines go to the listeners (Observer pattern);
//    every other line is a reply and goes into the replies queue.
//  - Screens and the Simulator call send() or request() to talk to the server.
public class Connection implements Runnable {

    // How long request() waits for the server's answer before giving up
    private static final int REPLY_TIMEOUT_SECONDS = 5;

    private final Socket socket;
    private final BufferedReader reader;
    private final PrintWriter writer;

    // Replies to our own requests. The reader thread puts lines in and
    // request() takes them out, so we use a thread-safe queue.
    private final BlockingQueue<String> replies = new LinkedBlockingQueue<>();

    // Everyone who wants POS and OFFLINE updates
    private final List<PositionListener> listeners = new ArrayList<>();

    // Only one request may wait for a reply at a time
    private final Object requestLock = new Object();

    private boolean closed = false;

    // Connects to the server and starts the reader thread
    public Connection(String host, int port) throws IOException {
        socket = new Socket(host, port);

        reader = new BufferedReader(new InputStreamReader(
                socket.getInputStream(), StandardCharsets.UTF_8));

        // true = flush after every println, so each line is sent at once
        writer = new PrintWriter(new OutputStreamWriter(
                socket.getOutputStream(), StandardCharsets.UTF_8), true);

        Thread readerThread = new Thread(this, "connection-reader");
        // A daemon thread does not keep the app running after the window closes
        readerThread.setDaemon(true);
        readerThread.start();
    }

    // ---------- Sending ----------

    // Sends one line and does not wait for an answer (used for POS)
    public synchronized void send(String line) throws IOException {
        if (isClosed()) {
            throw new IOException("Connection is closed.");
        }

        writer.println(line);

        if (writer.checkError()) {
            throw new IOException("Could not send to the server.");
        }
    }

    // Sends a command and waits for the one-line reply, e.g.
    // request("LOGIN;student1;student123") returns "OK;STUDENT" or "ERR;...".
    // Never call this on the JavaFX thread: it can wait up to 5 seconds.
    public String request(String command) throws IOException {
        synchronized (requestLock) {
            // Throw away old replies nobody waited for (for example an ERR
            // for a rejected POS), so they are not mistaken for our answer
            replies.clear();
            send(command);
            return nextReply();
        }
    }

    // Sends a command whose answer is many lines ending with "END",
    // e.g. requestList("ROUTES"). Returns the lines without "END".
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

    // Waits for the next reply from the reader thread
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

    // ---------- Receiving (reader thread) ----------

    @Override
    public void run() {
        try {
            String line;

            // readLine() blocks until a line arrives, and returns null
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

    // Decides where one incoming line goes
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
                    // Anything else is a reply to one of our requests
                    replies.add(line);
                    break;
            }

        } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
            // A broken line must not stop the reader thread: skip it
            System.err.println("Ignored bad line from server: " + line);
        }
    }

    // "POS;3;41.31;69.27" -> BusPosition -> every listener
    private void notifyPosition(String[] parts) {
        int busId = Integer.parseInt(parts[1]);
        double latitude = Double.parseDouble(parts[2]);
        double longitude = Double.parseDouble(parts[3]);

        BusPosition position = new BusPosition(busId, latitude, longitude, Instant.now());

        for (PositionListener listener : copyListeners()) {
            listener.onPosition(position);
        }
    }

    // "OFFLINE;3" -> every listener
    private void notifyOffline(String[] parts) {
        int busId = Integer.parseInt(parts[1]);

        for (PositionListener listener : copyListeners()) {
            listener.onOffline(busId);
        }
    }

    // ---------- Listeners (Observer pattern) ----------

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

    // We loop over a copy, so a screen can add or remove a listener
    // while the reader thread is notifying the others
    private List<PositionListener> copyListeners() {
        synchronized (listeners) {
            return new ArrayList<>(listeners);
        }
    }

    // ---------- Closing ----------

    public synchronized boolean isClosed() {
        return closed;
    }

    // Closing the socket also makes readLine() in the reader thread stop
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
