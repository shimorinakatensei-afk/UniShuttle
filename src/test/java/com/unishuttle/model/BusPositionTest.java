package com.unishuttle.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BusPositionTest {

    @Test
    void shouldCreateValidBusPosition() {
        Instant now = Instant.now();
        BusPosition position = new BusPosition(1, 41.339, 69.3356, now);

        assertEquals(1, position.getBusId());
        assertEquals(41.339, position.getLatitude());
        assertEquals(69.3356, position.getLongitude());
        assertEquals(now, position.getUpdatedAt());
    }

    @Test
    void shouldAcceptBoundaryCoordinates() {
        BusPosition position = new BusPosition(1, 90, 180, Instant.now());

        assertEquals(90, position.getLatitude());
        assertEquals(180, position.getLongitude());
    }

    @Test
    void shouldRejectZeroBusId() {
        assertThrows(IllegalArgumentException.class, () -> new BusPosition(0, 41.339, 69.3356, Instant.now()));
    }

    @Test
    void shouldRejectNegativeBusId() {
        assertThrows(IllegalArgumentException.class, () -> new BusPosition(-1, 41.339, 69.3356, Instant.now()));
    }

    @Test
    void shouldRejectLatitudeAbove90() {
        assertThrows(IllegalArgumentException.class, () -> new BusPosition(1, 91, 69.3356, Instant.now()));
    }

    @Test
    void shouldRejectLatitudeBelowMinus90() {
        assertThrows(IllegalArgumentException.class, () -> new BusPosition(1, -91, 69.3356, Instant.now()));
    }

    @Test
    void shouldRejectLongitudeAbove180() {
        assertThrows(IllegalArgumentException.class, () -> new BusPosition(1, 41.339, 181, Instant.now()));
    }

    @Test
    void shouldRejectLongitudeBelowMinus180() {
        assertThrows(IllegalArgumentException.class, () -> new BusPosition(1, 41.339, -181, Instant.now()));
    }

    @Test
    void shouldRejectNullUpdatedAt() {
        assertThrows(IllegalArgumentException.class, () -> new BusPosition(1, 41.339, 69.3356, null));
    }

    @Test
    void shouldRejectNaNLatitude() {
        assertThrows(IllegalArgumentException.class, () -> new BusPosition(1, Double.NaN, 69.3356, Instant.now()));
    }

    @Test
    void shouldRejectNaNLongitude() {
        assertThrows(IllegalArgumentException.class, () -> new BusPosition(1, 41.339, Double.NaN, Instant.now()));
    }
}