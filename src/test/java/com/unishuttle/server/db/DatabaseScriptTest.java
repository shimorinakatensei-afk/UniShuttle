package com.unishuttle.server.db;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class DatabaseScriptTest {

    @Test
    void shouldCreateTablesAndInsertSampleData() throws Exception {

        // Create an H2 database.
        try (Connection connection = DriverManager.getConnection(
                "jdbc:h2:mem:unishuttle_test",
                "sa",
                ""
        )) {

            // Execute 
            executeScript(connection, "/db/schema.sql");
            executeScript(connection, "/db/seed.sql");

            // Verify 
            assertEquals(3, countRows(connection, "users"));
            assertEquals(3, countRows(connection, "buses"));
            assertEquals(6, countRows(connection, "stops"));
            assertEquals(2, countRows(connection, "routes"));
            assertEquals(7, countRows(connection, "route_stops"));
        }
    }

  
    private void executeScript(
            Connection connection,
            String resourcePath
    ) throws Exception {

        InputStream input = getClass().getResourceAsStream(resourcePath);

        assertNotNull(input, "SQL file not found: " + resourcePath);

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(input, StandardCharsets.UTF_8));
             Statement statement = connection.createStatement()) {

            StringBuilder query = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {

                String trimmed = line.trim();

                // Ignore SQL comments
                if (trimmed.startsWith("--")) {
                    continue;
                }

                query.append(line).append("\n");

                // Execute when a SQL statement ends
                if (trimmed.endsWith(";")) {

                    String sql = query.toString().trim().replaceFirst(";$", "");

                    if (!sql.isBlank()) {
                        statement.execute(sql);
                    }

                    query.setLength(0);
                }
            }
        }
    }

    // Counts records in a database table
    private int countRows(Connection connection, String table)
            throws Exception {

        String sql = "SELECT COUNT(*) FROM " + table;

        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {

            result.next();
            return result.getInt(1);
        }
    }
}