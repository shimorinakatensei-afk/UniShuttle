package com.unishuttle.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StopTest {

    @Test
    void shouldCreateValidStop() {
        Stop stop = new Stop(1, "University Library", 41.339, 69.3356);

        assertEquals(1, stop.getId());
        assertEquals("University Library", stop.getName());
        assertEquals(41.339, stop.getLatitude());
        assertEquals(69.3356, stop.getLongitude());
    }

    @Test
    void shouldAllowZeroIdForNewStop() {
        Stop stop = new Stop(0, "University Library", 41.339, 69.3356);

        assertEquals(0, stop.getId());
    }

    @Test
    void shouldRejectNegativeId() {
        assertThrows(IllegalArgumentException.class, () -> new Stop(-1, "Library", 41.339, 69.3356));
    }

    @Test
    void shouldRejectNullName() {
        assertThrows(IllegalArgumentException.class, () -> new Stop(1, null, 41.339, 69.3356));
    }

    @Test
    void shouldRejectBlankName() {
        assertThrows(IllegalArgumentException.class, () -> new Stop(1, "   ", 41.339, 69.3356));
    }

    @Test
    void shouldRejectLatitudeAbove90() {
        assertThrows(IllegalArgumentException.class, () -> new Stop(1, "Library", 91, 69.3356));
    }

    @Test
    void shouldRejectLatitudeBelowMinus90() {
        assertThrows(IllegalArgumentException.class, () -> new Stop(1, "Library", -91, 69.3356));
    }

    @Test
    void shouldRejectLongitudeAbove180() {
        assertThrows(IllegalArgumentException.class, () -> new Stop(1, "Library", 41.339, 181));
    }



    @Test
    void shouldRejectLongitudeBelowMinus180() {
        assertThrows(IllegalArgumentException.class, () -> new Stop(1, "Library", 41.339, -181));
    }

    @Test
    void shouldTrimNameWhitespace() {
        Stop stop = new Stop(1, "  University Library  ", 41.339, 69.3356);

        assertEquals("University Library", stop.getName());
    }


    @Test
    void shouldRejectNaNLatitude() {
        assertThrows(IllegalArgumentException.class, () -> new Stop(1, "Library", Double.NaN, 69.3356));
    }

    @Test
    void shouldRejectNaNLongitude() {
        assertThrows(IllegalArgumentException.class, () -> new Stop(1, "Library", 41.339, Double.NaN));
    }

    @Test
    void shouldRejectInfiniteLatitude() {
        assertThrows(IllegalArgumentException.class, () -> new Stop(1, "Library", Double.POSITIVE_INFINITY, 69.3356));
    }

    @Test
    void shouldRejectInfiniteLongitude() {
        assertThrows(IllegalArgumentException.class, () -> new Stop(1, "Library", 41.339, Double.NEGATIVE_INFINITY));
    }
}