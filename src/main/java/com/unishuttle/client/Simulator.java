package com.unishuttle.client;

import com.unishuttle.model.Stop;
import com.unishuttle.util.GeoUtils;

import java.io.IOException;
import java.util.List;

public class Simulator extends Thread {

    // Lets the driver screen show what the simulator is doing
    public interface StatusListener {
        void onStatus(String message);
    }

    public static final int SEND_INTERVAL_MS = 2000;

    // 30 km/h for 2 seconds = about 17 metres per step
    public static final double STEP_KM =
            EtaCalculator.AVERAGE_SPEED_KMH * SEND_INTERVAL_MS / 3_600_000.0;

    private final Connection connection;
    private final int busId;
    private final List<Stop> stops;
    private final StatusListener statusListener;

    private boolean running = true;

    public Simulator(Connection connection, int busId, List<Stop> stops, StatusListener statusListener) {
        super("simulator-bus-" + busId);

        if (stops.size() < 2) {
            throw new IllegalArgumentException("A route needs at least two stops.");
        }

        this.connection = connection;
        this.busId = busId;
        this.stops = stops;
        this.statusListener = statusListener;

        // Do not keep the app alive after the window is closed
        setDaemon(true);
    }

    @Override
    public void run() {
        // Start at the first stop and drive towards the second
        Stop first = stops.get(0);
        double[] position = {first.getLatitude(), first.getLongitude()};
        int nextStop = 1;

        while (isRunning()) {
            Stop target = stops.get(nextStop);

            try {
                connection.send("POS;" + busId + ";" + position[0] + ";" + position[1]);
                statusListener.onStatus(String.format(
                        "Bus %d at %.5f, %.5f - driving to %s",
                        busId, position[0], position[1], target.getName()));

                Thread.sleep(SEND_INTERVAL_MS);

            } catch (IOException e) {
                statusListener.onStatus("Connection lost: " + e.getMessage());
                return;

            } catch (InterruptedException e) {
                // stopSimulation() interrupts the sleep
                break;
            }

            position = moveTowards(position, target.getLatitude(), target.getLongitude(), STEP_KM);

            // Reached the stop? Then head for the next one (wrap around to the first)
            if (position[0] == target.getLatitude() && position[1] == target.getLongitude()) {
                nextStop = (nextStop + 1) % stops.size();
            }
        }

        statusListener.onStatus("Trip stopped.");
    }

    /**
     * Moves a point stepKm towards a target. If the target is closer than one
     * step, returns the target itself. Returns a new {lat, lon} array.
     */
    public static double[] moveTowards(double[] from, double toLat, double toLon, double stepKm) {
        double distance = GeoUtils.distance(from[0], from[1], toLat, toLon);

        if (distance <= stepKm) {
            return new double[] {toLat, toLon};
        }

        // Over short distances, moving the same fraction of the way
        // in latitude and longitude is accurate enough
        double fraction = stepKm / distance;

        double lat = from[0] + (toLat - from[0]) * fraction;
        double lon = from[1] + (toLon - from[1]) * fraction;

        return new double[] {lat, lon};
    }

    public synchronized boolean isRunning() {
        return running;
    }

    // Asks the thread to finish; interrupt() wakes it from Thread.sleep()
    public void stopSimulation() {
        synchronized (this) {
            running = false;
        }
        interrupt();
    }
}