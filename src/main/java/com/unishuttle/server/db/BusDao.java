
package com.unishuttle.server.db;

import com.unishuttle.model.Bus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

// Handles database operations for Bus objects

public class BusDao implements Repository<Bus> {

    private final Database database;

    public BusDao() {
    this(Database.getInstance());
}

    BusDao(Database database) {
        this.database = Objects.requireNonNull(database);
    }

    // Retrieve all buses
    @Override
    public List<Bus> findAll() throws SQLException {

        String sql = "SELECT id, plate, capacity FROM buses ORDER BY id";

        Connection connection = database.getConnection();

        synchronized (connection) {
            List<Bus> buses = new ArrayList<>();

            try (PreparedStatement statement =
                         connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    Bus bus = new Bus(
                            result.getInt("id"),
                            result.getString("plate"),
                            result.getInt("capacity")
                    );

                    buses.add(bus);
                }
            }

            return buses;
        }
    }

    // Find a bus using ID
    @Override
    public Optional<Bus> findById(int id) throws SQLException {

        String sql = "SELECT id, plate, capacity FROM buses WHERE id = ?";

        Connection connection = database.getConnection();

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, id);

                try (ResultSet result = statement.executeQuery()) {

                    if (result.next()) {

                        Bus bus = new Bus(
                                result.getInt("id"),
                                result.getString("plate"),
                                result.getInt("capacity")
                        );

                        return Optional.of(bus);
                    }
                }
            }
        }

        return Optional.empty();
    }

    // Insert a new bus and return ID.
    @Override
    public int save(Bus bus) throws SQLException {

        Objects.requireNonNull(bus, "Bus cannot be null.");

        if (bus.getId() != 0) {
            throw new IllegalArgumentException("New bus must have ID 0");
        }

        String sql = "INSERT INTO buses (plate, capacity) VALUES (?, ?)";

        Connection connection = database.getConnection();

        synchronized (connection) {
            try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

                statement.setString(1, bus.getPlate());
                statement.setInt(2, bus.getCapacity());

                statement.executeUpdate();

                try (ResultSet keys = statement.getGeneratedKeys()) {

                    if (keys.next()) {
                        return keys.getInt(1);
                    }

                    throw new SQLException("Failed to retrieve bus ID");
                }
            }
        }
    }

    // Update an existing bus
    public boolean update(Bus bus) throws SQLException {

        Objects.requireNonNull(bus, "Bus cannot be null.");

        if (bus.getId() <= 0) {
            throw new IllegalArgumentException("Existing bus must have a positive ID ");
        }

        String sql = "UPDATE buses SET plate = ?, capacity = ? WHERE id = ?";

        Connection connection = database.getConnection();

        synchronized (connection) {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setString(1, bus.getPlate());
                statement.setInt(2, bus.getCapacity());
                statement.setInt(3, bus.getId());

                return statement.executeUpdate() > 0;
            }
        }
    }

    // Delete a bus using ID
    @Override
    public boolean delete(int id) throws SQLException {

        String sql = "DELETE FROM buses WHERE id = ?";

        Connection connection = database.getConnection();

        synchronized (connection) {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setInt(1, id);

                return statement.executeUpdate() > 0;
            }
        }
    }
}
