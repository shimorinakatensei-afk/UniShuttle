package com.unishuttle.model;

// For an university that using shuttle bus stop
public class Stop {

    private final int id;
    private final String name;
    private final double latitude;
    private final double longitude;

    // Constructor
    public Stop(int id, String name, double latitude, double longitude) {

        if (id < 0) {
            throw new IllegalArgumentException("Stop ID cannot be negative.");
        }

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Stop name can not be empty ");
        }

        if (!Double.isFinite(latitude) || latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException("Invalid latitude");
        }

        if (!Double.isFinite(longitude) || longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("Invalid longitude");
        }

        this.id = id;
        this.name = name.trim();
        this.latitude = latitude;
        this.longitude = longitude;
    }

    // Getters
    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    @Override
    public String toString() {
        return "Stop{" + "id=" + id + ", name='" + name + '\'' + ", latitude=" + latitude + ", longitude=" + longitude + '}';
    }
}