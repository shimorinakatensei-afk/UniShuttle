package com.unishuttle.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserFactoryTest {

    @Test
    void shouldCreateStudent() {
        User user = UserFactory.create("STUDENT", 1, "roman");

        assertInstanceOf(Student.class, user);
        assertEquals("STUDENT", user.getRole());
    }


    @Test
    void shouldCreateDriver() {
        User user = UserFactory.create("DRIVER", 2, "driver1");

        assertInstanceOf(Driver.class, user);
        assertEquals("DRIVER", user.getRole());
    }

    @Test
    void shouldCreateAdmin() {
        User user = UserFactory.create("ADMIN", 3, "admin1");

        assertInstanceOf(Admin.class, user);
        assertEquals("ADMIN", user.getRole());
    }




    @Test
    void shouldAcceptLowercaseRole() {
        User user = UserFactory.create("student", 1, "roman");

        assertInstanceOf(Student.class, user);
    }

    @Test
    void shouldTrimRoleWhitespace() {
        User user = UserFactory.create("  DRIVER  ", 2, "driver1");

        assertInstanceOf(Driver.class, user);
    }

    @Test
    void shouldRejectNullRole() {
        assertThrows(IllegalArgumentException.class, () -> UserFactory.create(null, 1, "roman"));
    }

    @Test
    void shouldRejectBlankRole() {
        assertThrows(IllegalArgumentException.class, () -> UserFactory.create("   ", 1, "roman"));
    }

    @Test
    void shouldRejectUnknownRole() {
        assertThrows(IllegalArgumentException.class, () -> UserFactory.create("MANAGER", 1, "roman"));
    }




    @Test
    void shouldRejectInvalidUserId() {
        assertThrows(IllegalArgumentException.class, () -> UserFactory.create("STUDENT", 0, "roman"));
    }

    @Test
    void shouldRejectNullUsername() {
        assertThrows(IllegalArgumentException.class, () -> UserFactory.create("STUDENT", 1, null));
    }


}