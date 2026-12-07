package com.unishuttle.client;

public final class EtaCalculator {

    // average shuttle speed used for all estimates
    public static final double AVERAGE_SPEED_KMH = 30.0;

    private EtaCalculator() {
    }

    // distance in km 
    public static int minutes(double distanceKm) {
        if (distanceKm < 0 || Double.isNaN(distanceKm)) {
            throw new IllegalArgumentException("Distance cannot be negative.");
        }

        double hours = distanceKm / AVERAGE_SPEED_KMH;
        return (int) Math.ceil(hours * 60);
    }
}