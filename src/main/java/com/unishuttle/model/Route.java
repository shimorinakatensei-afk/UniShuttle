package com.unishuttle.model;
import java.util.List;


public class Route {

    private final int id;
    private final String name;
    private final List<Stop> stops;

    // Constructor
    public Route(int id, String name, List<Stop> stops) {

        if (id < 0) {
            throw new IllegalArgumentException("Route ID cannot be negative.");
        }

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Route name cannot be empty");
        }

        if (stops == null) {
            throw new IllegalArgumentException("Stops list cannot be null");
        }

        this.id = id;
        this.name = name.trim();
        this.stops = List.copyOf(stops);
    }

    // Getters
    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<Stop> getStops() {
        return stops;
    }

    @Override
    public String toString() {
        return "Route{" + "id=" + id + ", name='" + name + '\'' + ", numberOfStops=" + stops.size() + '}';
    }
}