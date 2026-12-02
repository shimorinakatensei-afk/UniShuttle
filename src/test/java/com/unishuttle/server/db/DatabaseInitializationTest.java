
package com.unishuttle.server.db;

import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class DatabaseInitializationTest {

    @Test
    void shouldInitializeDatabaseSuccessfully() throws Exception {

        // Use a fresh in-memory database for this test
        Database database = new Database("jdbc:h2:mem:unishuttle_initialization_test");

        try {
            database.initialize();

            Connection connection = database.getConnection();

            assertNotNull(connection);

            // Verify sample users
            assertEquals(3, count(connection, "SELECT COUNT(*) FROM users WHERE username IN ('student1', 'driver1', 'admin1')"));

            // Verify sample buses
            assertEquals(3, count(connection, "SELECT COUNT(*) FROM buses WHERE plate IN ('01 A 001 AA', '01 A 002 AA', '01 A 003 AA')"));

            // Verify stops
            assertEquals(6, count(connection, "SELECT COUNT(*) FROM stops"));

            // Verify routes
            assertEquals(2, count(connection, "SELECT COUNT(*) FROM routes"));

            // Verify route-stop relationships
            assertEquals(7, count(connection, "SELECT COUNT(*) FROM route_stops"));

        } finally {
            database.close();
        }
    }

    private int count(Connection connection, String sql) throws Exception {
        try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery(sql)) {
            result.next();
            return result.getInt(1);
        }
    }
}
