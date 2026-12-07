package com.unishuttle.model;

public class Bus {
    
    private final int id;
    private final String plate;
    private final int capacity;

    // Constructor
    public Bus(int id, String plate, int capacity) {

        if (id < 0) {
            throw new IllegalArgumentException("Bus ID cannot be negative.");
        }

        if (plate == null || plate.isBlank()) {
            throw new IllegalArgumentException("Bus plate cannot be empty ");
        }

        if (capacity <= 0) {
            throw new IllegalArgumentException("Bus capacity must be positive");
        }

        this.id = id;
        this.plate = plate.trim();
        this.capacity = capacity;
    }

    // Getters
    public int getId() {
        return id;
    }

    public String getPlate() {
        return plate;
    }

    public int getCapacity() {
        return capacity;
    }

    @Override
    public String toString() {
        return "Bus{" + "id=" + id + ", plate='" + plate + '\'' + ", capacity=" + capacity + '}';
    }
}