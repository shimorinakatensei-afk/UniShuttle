package com.unishuttle.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BusTest {

    @Test
    void shouldCreateValidBus() {
        Bus bus = new Bus(1, "01 A 001 AA", 30);

        assertEquals(1, bus.getId());
        assertEquals("01 A 001 AA", bus.getPlate());
        assertEquals(30, bus.getCapacity());
    }

    @Test
    void shouldAllowZeroIdForNewBus() {
        Bus bus = new Bus(0, "01 A 001 AA", 30);

        assertEquals(0, bus.getId());
    }

    @Test
    void shouldRejectNegativeId() {
        assertThrows(IllegalArgumentException.class, () -> new Bus(-1, "01 A 001 AA", 30));
    }

    @Test
    void shouldRejectNullPlate() {
        assertThrows(IllegalArgumentException.class, () -> new Bus(1, null, 30));
    }

    @Test
    void shouldRejectBlankPlate() {
        assertThrows(IllegalArgumentException.class, () -> new Bus(1, "   ", 30));
    }

    @Test
    void shouldRejectZeroCapacity() {
        assertThrows(IllegalArgumentException.class, () -> new Bus(1, "01 A 001 AA", 0));
    }

    @Test
    void shouldRejectNegativeCapacity() {
        assertThrows(IllegalArgumentException.class, () -> new Bus(1, "01 A 001 AA", -10));
    }

    @Test
    void shouldTrimPlateWhitespace() {
        Bus bus = new Bus(1, "  01 A 001 AA  ", 30);

        assertEquals("01 A 001 AA", bus.getPlate());
    }
}