
package com.unishuttle.server.db;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

// Manages the H2 database connection.
public class Database {

    private static final String URL = "jdbc:h2:./data/unishuttle";
    private static final String USER = "sa";
    private static final String PASSWORD = "";

    
    private final String url;

    // One instance of db
    private static final Database INSTANCE = new Database();

    private Connection connection;

    // Private constructor 
    private Database() {
        this.url = URL;
    }

    // constructor for database tests
    Database(String url) {

        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("Database URL cannot be empty.");
        }

        this.url = url;
    }

    // Returns the single Database instance
    public static Database getInstance() {
        return INSTANCE;
    }

    // Opens the database connection when needed
    public synchronized Connection getConnection()
            throws SQLException {

        if (connection == null || connection.isClosed()) {

            connection = DriverManager.getConnection(url, USER, PASSWORD);
        }

        return connection;
    }

    // Initializes the database and inserts sample data
    public synchronized void initialize()
            throws SQLException, IOException {

        Files.createDirectories(Path.of("data"));

        Connection conn = getConnection();

        executeSqlScript(conn, "/db/schema.sql");

        if (isDatabaseEmpty(conn)) {

            executeSqlScript(conn, "/db/seed.sql");

            System.out.println("Sample data inserted successfully.");
        }

        System.out.println("Database initialized successfully.");
    }

    // Checks whether the users table contains records
    private boolean isDatabaseEmpty(Connection conn)
            throws SQLException {

        String sql = "SELECT COUNT(*) FROM users";

        try (Statement statement = conn.createStatement();
             ResultSet result = statement.executeQuery(sql)) {

            result.next();

            return result.getInt(1) == 0;
        }
    }

    // Reads and executes an SQL 
    private void executeSqlScript(
            Connection conn, String resourcePath)
            throws SQLException, IOException {

        InputStream input = getClass()
                .getResourceAsStream(resourcePath);

        if (input == null) {

            throw new IOException(
                    "SQL resource not found: " + resourcePath
            );
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {

            StringBuilder sql = new StringBuilder();

            String line;

            while ((line = reader.readLine()) != null) {

                String trimmed = line.trim();

                // Ignore SQL comment lines
                if (trimmed.startsWith("--")) {
                    continue;
                }

                sql.append(line).append("\n");
            }

            String[] statements = sql.toString().split(";");

            try (Statement statement = conn.createStatement()) {

                for (String query : statements) {

                    if (!query.isBlank()) {
                        statement.execute(query);
                    }
                }
            }
        }
    }

    // Closes the database connection
    public synchronized void close() throws SQLException {

        if (connection != null && !connection.isClosed()) {

            connection.close();
            connection = null;
        }
    }
}
