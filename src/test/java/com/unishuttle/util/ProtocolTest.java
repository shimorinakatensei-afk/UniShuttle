package com.unishuttle.util;

import com.unishuttle.exception.InvalidCommandException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProtocolTest {

    @Test
    void shouldParseValidPositionCommand()
            throws InvalidCommandException {

        String[] parts = Protocol.parse("POS;1;41.3111;69.2797");

        assertArrayEquals(new String[]{"POS", "1", "41.3111", "69.2797"},parts);
    }

    @Test
    void shouldNormalizeCommandName()
            throws InvalidCommandException {

        String[] parts = Protocol.parse("login;student1;student123");

        assertEquals("LOGIN", parts[0]);
    }

    @Test
    void shouldRejectEmptyCommand() {

        assertThrows(
                InvalidCommandException.class,
                () -> Protocol.parse("")
        );
    }

    @Test
    void shouldRejectNullCommand() {

        assertThrows(InvalidCommandException.class,() -> Protocol.parse(null));
    }

    @Test
    void shouldPreserveEmptyFields()
            throws InvalidCommandException {

        String[] parts = Protocol.parse("LOGIN;student1;");

        assertEquals(3, parts.length);
        assertEquals("", parts[2]);
    }

    @Test
    void shouldRejectIncorrectFieldCount() {

        String[] parts = {"POS", "1", "41.3111"};

        assertThrows(InvalidCommandException.class,() -> Protocol.requireFieldCount(parts, 4));
    }
}