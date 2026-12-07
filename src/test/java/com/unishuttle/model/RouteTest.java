package com.unishuttle.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RouteTest {

    @Test
    void shouldCreateValidRoute() {
        Stop stop1 = new Stop(1, "University Library", 41.339, 69.3356);
        Stop stop2 = new Stop(2, "Main Building", 41.340, 69.3360);

        Route route = new Route(1, "Campus Loop", List.of(stop1, stop2));

        assertEquals(1, route.getId());
        assertEquals("Campus Loop", route.getName());
        assertEquals(2, route.getStops().size());
        assertEquals(stop1, route.getStops().get(0));
    }

    @Test
    void shouldAllowZeroIdForNewRoute() {
        Route route = new Route(0, "Campus Loop", List.of());

        assertEquals(0, route.getId());
    }

    @Test
    void shouldRejectNegativeId() {
        assertThrows(IllegalArgumentException.class, () -> new Route(-1, "Campus Loop", List.of()));
    }

    @Test
    void shouldRejectNullName() {
        assertThrows(IllegalArgumentException.class, () -> new Route(1, null, List.of()));
    }

    @Test
    void shouldRejectBlankName() {
        assertThrows(IllegalArgumentException.class, () -> new Route(1, "   ", List.of()));
    }

    @Test
    void shouldRejectNullStopsList() {
        assertThrows(IllegalArgumentException.class, () -> new Route(1, "Campus Loop", null));
    }

    @Test
    void shouldRejectNullStopInsideList() {
        assertThrows(NullPointerException.class, () -> new Route(1, "Campus Loop", java.util.Arrays.asList((Stop) null)));
    }

    @Test
    void shouldTrimNameWhitespace() {
        Route route = new Route(1, "  Campus Loop  ", List.of());

        assertEquals("Campus Loop", route.getName());
    }

    @Test
    void shouldReturnUnmodifiableStopsList() {
        Stop stop = new Stop(1, "University Library", 41.339, 69.3356);
        Route route = new Route(1, "Campus Loop", List.of(stop));

        assertThrows(UnsupportedOperationException.class, () -> route.getStops().add(stop));
    }
}