package com.unishuttle.util;

import com.unishuttle.exception.InvalidCommandException;
import java.util.Locale;


public final class Protocol {

    // Supported command names
    public static final String LOGIN = "LOGIN";
    public static final String ROUTES = "ROUTES";
    public static final String STOPS = "STOPS";
    public static final String BUSES = "BUSES";
    public static final String POS = "POS";
    public static final String OFFLINE = "OFFLINE";

    public static final String ADD_BUS = "ADD_BUS";
    public static final String DEL_BUS = "DEL_BUS";
    public static final String ADD_STOP = "ADD_STOP";
    public static final String DEL_STOP = "DEL_STOP";
    public static final String ADD_ROUTE = "ADD_ROUTE";
    public static final String DEL_ROUTE = "DEL_ROUTE";

    // Prevent object creation
    private Protocol() {
    }


    // Splits an incoming message
    // From (LOGIN;student1;student123) to ["LOGIN", "student1", "student123"]



    public static String[] parse(String line)
            throws InvalidCommandException {

        if (line == null || line.isBlank()) {
            throw new InvalidCommandException(
                    "Command cannot be empty."
            );
        }

        String[] parts = line.split(";", -1);

        parts[0] = parts[0].trim().toUpperCase(Locale.ROOT);

        if (parts[0].isEmpty()) {
            throw new InvalidCommandException(
                    "Command name is missing."
            );
        }

        return parts;
    }


    public static void requireFieldCount(
            String[] parts, int expected)
            throws InvalidCommandException {

        if (parts == null || parts.length != expected) {
            throw new InvalidCommandException(
                    "Invalid number of command fields."
            );
        }
    }
}