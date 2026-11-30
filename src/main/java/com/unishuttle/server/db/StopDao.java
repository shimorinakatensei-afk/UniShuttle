
package com.unishuttle.server.db;
import com.unishuttle.model.Stop;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;


public class StopDao implements Repository<Stop> {

    private final Database database;

    public StopDao() {
        this(Database.getInstance());
    }

    StopDao(Database database) {
        this.database = Objects.requireNonNull(database);
    }

    // Retrieve all stops
    @Override
    public List<Stop> findAll() throws SQLException {

        String sql = "SELECT id, name, lat, lon FROM stops ORDER BY id";

        Connection connection = database.getConnection();

        synchronized (connection) {

            List<Stop> stops = new ArrayList<>();

            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    Stop stop = new Stop(
                            result.getInt("id"),
                            result.getString("name"),
                            result.getDouble("lat"),
                            result.getDouble("lon")
                    );

                    stops.add(stop);
                }
            }

            return stops;
        }
    }

    // Find a stop using ID
    @Override
    public Optional<Stop> findById(int id) throws SQLException {

        String sql = "SELECT id, name, lat, lon FROM stops WHERE id = ?";

        Connection connection = database.getConnection();

        synchronized (connection) {

            try (PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setInt(1, id);

                try (ResultSet result = statement.executeQuery()) {

                    if (result.next()) {

                        Stop stop = new Stop(
                                result.getInt("id"),
                                result.getString("name"),
                                result.getDouble("lat"),
                                result.getDouble("lon")
                        );

                        return Optional.of(stop);
                    }
                }
            }
        }

        return Optional.empty();
    }

    // Insert a new stop and return ID
    @Override
    public int save(Stop stop) throws SQLException {

        Objects.requireNonNull(stop, "Stop cannot be null.");

        if (stop.getId() != 0) {
            throw new IllegalArgumentException("New stop must have ID 0.");
        }

        String sql = "INSERT INTO stops (name, lat, lon) VALUES (?, ?, ?)";

        Connection connection = database.getConnection();

        synchronized (connection) {

            try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

                statement.setString(1, stop.getName());
                statement.setDouble(2, stop.getLatitude());
                statement.setDouble(3, stop.getLongitude());

                statement.executeUpdate();

                try (ResultSet keys = statement.getGeneratedKeys()) {

                    if (keys.next()) {
                        return keys.getInt(1);
                    }

                    throw new SQLException("Failed to retrieve generated stop ID.");
                }
            }
        }
    }

    // Update an existing stop
    public boolean update(Stop stop) throws SQLException {

        Objects.requireNonNull(stop, "Stop cannot be null.");

        if (stop.getId() <= 0) {
            throw new IllegalArgumentException("Existing stop must have a positive ID.");
        }

        String sql = "UPDATE stops SET name = ?, lat = ?, lon = ? WHERE id = ?";

        Connection connection = database.getConnection();

        synchronized (connection) {

            try (PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setString(1, stop.getName());
                statement.setDouble(2, stop.getLatitude());
                statement.setDouble(3, stop.getLongitude());
                statement.setInt(4, stop.getId());

                return statement.executeUpdate() > 0;
            }
        }
    }

    // Delete a stop using ID
    @Override
    public boolean delete(int id) throws SQLException {

        String sql = "DELETE FROM stops WHERE id = ?";

        Connection connection = database.getConnection();

        synchronized (connection) {

            try (PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setInt(1, id);

                return statement.executeUpdate() > 0;
            }
        }
    }
}
