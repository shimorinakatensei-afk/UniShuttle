package com.unishuttle.client;

import com.unishuttle.model.BusPosition;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Tests Connection against a small fake server, so the real server
// and database are not needed.
class ConnectionTest {

    private ServerSocket fakeServer;
    private Socket serverSide;
    private BufferedReader fromClient;
    private PrintWriter toClient;
    private Connection connection;

    @BeforeEach
    void setUp() throws IOException {
        // Port 0 = let the system pick any free port
        fakeServer = new ServerSocket(0);
        connection = new Connection("localhost", fakeServer.getLocalPort());

        serverSide = fakeServer.accept();
        fromClient = new BufferedReader(new InputStreamReader(
                serverSide.getInputStream(), StandardCharsets.UTF_8));
        toClient = new PrintWriter(serverSide.getOutputStream(), true);
    }

    @AfterEach
    void tearDown() throws IOException {
        connection.close();
        serverSide.close();
        fakeServer.close();
    }

    @Test
    void requestSendsCommandAndReturnsReply() throws Exception {
        FakeReply fake = new FakeReply("OK;STUDENT");
        fake.start();

        String reply = connection.request("LOGIN;student1;student123");

        fake.join();
        assertEquals("LOGIN;student1;student123", fake.received);
        assertEquals("OK;STUDENT", reply);
    }

    @Test
    void requestListCollectsLinesUntilEnd() throws Exception {
        new FakeReply("BUS;1;01 A 001 AA;30", "BUS;2;01 A 002 AA;35", "END").start();

        List<String> lines = connection.requestList("BUSES");

        assertEquals(List.of("BUS;1;01 A 001 AA;30", "BUS;2;01 A 002 AA;35"), lines);
    }

    @Test
    void requestListThrowsOnError() {
        new FakeReply("ERR;Access denied.").start();

        IOException e = assertThrows(IOException.class,
                () -> connection.requestList("BUSES"));

        assertEquals("Access denied.", e.getMessage());
    }

    @Test
    void positionGoesToListenerNotToReply() throws Exception {
        TestListener listener = new TestListener();
        connection.addListener(listener);

        // A POS broadcast arrives just before the real answer
        new FakeReply("POS;3;41.31;69.27", "OK;DRIVER").start();

        String reply = connection.request("LOGIN;driver1;driver123");

        assertEquals("OK;DRIVER", reply);

        BusPosition position = listener.positions.poll(2, TimeUnit.SECONDS);
        assertNotNull(position);
        assertEquals(3, position.getBusId());
        assertEquals(41.31, position.getLatitude());
        assertEquals(69.27, position.getLongitude());
    }

    @Test
    void offlineGoesToListener() throws Exception {
        TestListener listener = new TestListener();
        connection.addListener(listener);

        toClient.println("OFFLINE;2");

        assertEquals(2, listener.offlineBuses.poll(2, TimeUnit.SECONDS));
    }

    @Test
    void badLineIsSkippedAndReadingContinues() throws Exception {
        TestListener listener = new TestListener();
        connection.addListener(listener);

        toClient.println("POS;abc;1;2");
        toClient.println("POS;1;41.3;69.2");

        BusPosition position = listener.positions.poll(2, TimeUnit.SECONDS);
        assertNotNull(position);
        assertEquals(1, position.getBusId());
    }

    @Test
    void sendFailsAfterClose() {
        connection.close();

        assertTrue(connection.isClosed());
        assertThrows(IOException.class, () -> connection.send("POS;1;41.3;69.2"));
    }

    // ---------- Helpers ----------

    // Plays the server for one request: reads one line, then answers
    private class FakeReply extends Thread {

        private final String[] answer;
        private String received;

        FakeReply(String... answer) {
            this.answer = answer;
            setDaemon(true);
        }

        @Override
        public void run() {
            try {
                received = fromClient.readLine();
                for (String line : answer) {
                    toClient.println(line);
                }
            } catch (IOException e) {
                System.err.println("Fake server failed: " + e.getMessage());
            }
        }
    }

    // Collects what the Connection passes to its listeners
    private static class TestListener implements PositionListener {

        private final BlockingQueue<BusPosition> positions = new LinkedBlockingQueue<>();
        private final BlockingQueue<Integer> offlineBuses = new LinkedBlockingQueue<>();

        @Override
        public void onPosition(BusPosition position) {
            positions.add(position);
        }

        @Override
        public void onOffline(int busId) {
            offlineBuses.add(busId);
        }
    }
}
