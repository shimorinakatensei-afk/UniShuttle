package com.unishuttle.client;

public final class EtaCalculator {

    // Average shuttle speed used for all estimates
    public static final double AVERAGE_SPEED_KMH = 30.0;

    private EtaCalculator() {
    }

    // Distance in km -> whole minutes, rounded up (a bus 10 s away shows 1 min)
    public static int minutes(double distanceKm) {
        if (distanceKm < 0 || Double.isNaN(distanceKm)) {
            throw new IllegalArgumentException("Distance cannot be negative.");
        }

        double hours = distanceKm / AVERAGE_SPEED_KMH;
        return (int) Math.ceil(hours * 60);
    }
}