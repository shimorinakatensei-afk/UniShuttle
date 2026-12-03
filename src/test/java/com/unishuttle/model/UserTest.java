package com.unishuttle.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserTest {

    @Test
    void shouldCreateValidStudent() {
        Student student = new Student(1, "roman");

        assertEquals(1, student.getId());
        assertEquals("roman", student.getUsername());
        assertEquals("STUDENT", student.getRole());
    }

    @Test
    void shouldCreateValidDriver() {
        Driver driver = new Driver(2, "driver1");

        assertEquals(2, driver.getId());
        assertEquals("driver1", driver.getUsername());
        assertEquals("DRIVER", driver.getRole());
    }

    @Test
    void shouldCreateValidAdmin() {
        Admin admin = new Admin(3, "admin1");

        assertEquals(3, admin.getId());
        assertEquals("admin1", admin.getUsername());
        assertEquals("ADMIN", admin.getRole());
    }

    @Test
    void shouldRejectZeroId() {
        assertThrows(IllegalArgumentException.class, () -> new Student(0, "roman"));
    }

    @Test
    void shouldRejectNegativeId() {
        assertThrows(IllegalArgumentException.class, () -> new Driver(-1, "driver1"));
    }

    @Test
    void shouldRejectNullUsername() {
        assertThrows(IllegalArgumentException.class, () -> new Student(1, null));
    }

    @Test
    void shouldRejectBlankUsername() {
        assertThrows(IllegalArgumentException.class, () -> new Admin(3, "   "));
    }

    @Test
    void shouldTrimUsernameWhitespace() {
        Student student = new Student(1, "  roman  ");

        assertEquals("roman", student.getUsername());
    }
}