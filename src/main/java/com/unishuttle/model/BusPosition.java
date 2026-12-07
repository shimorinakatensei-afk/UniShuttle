package com.unishuttle.model;
import java.time.Instant;


public class BusPosition {

    private final int busId;
    private final double latitude;
    private final double longitude;
    private final Instant updatedAt;

    private static final long OFFLINE_TIMEOUT_SECONDS = 30;

    // Constructor
    public BusPosition(int busId, double latitude, double longitude, Instant updatedAt) {

        if (busId <= 0) {
            throw new IllegalArgumentException("Bus ID must be positive ");
        }

        if (!Double.isFinite(latitude) || latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException("Invalid latitude");
        }

        if (!Double.isFinite(longitude) || longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("Invalid longitude");
        }

        if (updatedAt == null) {
            throw new IllegalArgumentException("Update time cannot be null");
        }

        this.busId = busId;
        this.latitude = latitude;
        this.longitude = longitude;
        this.updatedAt = updatedAt;
    }

    // Getters
    public int getBusId() {
        return busId;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    // Checks whether the bus has been inactive for 30 seconds
    public boolean isOffline() {
        return Instant.now().isAfter(updatedAt.plusSeconds(OFFLINE_TIMEOUT_SECONDS));
    }

    @Override
    public String toString() {
        return "BusPosition{" + "busId=" + busId + ", latitude=" + latitude + ", longitude=" + longitude + ", updatedAt=" + updatedAt + ", offline=" + isOffline() + '}';
    }
}