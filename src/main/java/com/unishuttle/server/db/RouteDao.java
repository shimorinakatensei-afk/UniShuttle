package com.unishuttle.server.db;

import com.unishuttle.model.Route;
import com.unishuttle.model.Stop;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;


public class RouteDao implements Repository<Route> {

    private final Database database;

    public RouteDao() {
        this(Database.getInstance());
    }

    RouteDao(Database database) {
        this.database = Objects.requireNonNull(database);
    }

    // Retrieve all routes with their stops in the correct order.
    @Override
    public List<Route> findAll() throws SQLException {

        String sql = "SELECT id, name FROM routes ORDER BY id";

        Connection connection = database.getConnection();

        synchronized (connection) {

            Map<Integer, String> routeData = new LinkedHashMap<>();

            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    routeData.put(result.getInt("id"), result.getString("name"));
                }
            }

            List<Route> routes = new ArrayList<>();

            for (Map.Entry<Integer, String> entry
                    : routeData.entrySet()) {

                routes.add(new Route(
                        entry.getKey(),
                        entry.getValue(),
                        findStops(connection, entry.getKey())
                ));
            }

            return routes;
        }
    }

    // Find a route by ID
    @Override
    public Optional<Route> findById(int id) throws SQLException {

        String sql = "SELECT id, name FROM routes WHERE id = ?";

        Connection connection = database.getConnection();

        synchronized (connection) {

            String name = null;

            try (PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setInt(1, id);

                try (ResultSet result = statement.executeQuery()) {

                    if (result.next()) {
                        name = result.getString("name");
                    }
                }
            }

            if (name == null) {
                return Optional.empty();
            }

            return Optional.of(new Route(id,name,findStops(connection, id)));
        }
    }

    // Retrieve stops belonging to a route in sequence order
    private List<Stop> findStops(
            Connection connection, int routeId)
            throws SQLException {

        String sql =
                "SELECT s.id, s.name, s.lat, s.lon " +
                "FROM stops s " +
                "JOIN route_stops rs ON s.id = rs.stop_id " +
                "WHERE rs.route_id = ? " +
                "ORDER BY rs.seq";

        List<Stop> stops = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, routeId);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    stops.add(new Stop(
                            result.getInt("id"),
                            result.getString("name"),
                            result.getDouble("lat"),
                            result.getDouble("lon")
                    ));
                }
            }
        }

        return stops;
    }

    // Insert a new route and its stop relationships
    @Override
    public int save(Route route) throws SQLException {

        Objects.requireNonNull(route, "Route cannot be null.");

        if (route.getId() != 0) {
            throw new IllegalArgumentException(
                    "New route must have ID 0."
            );
        }

        validateStops(route.getStops());

        String sql = "INSERT INTO routes (name) VALUES (?)";

        Connection connection = database.getConnection();

        synchronized (connection) {

            boolean originalAutoCommit = connection.getAutoCommit();

            connection.setAutoCommit(false);

            try {

                int generatedId;

                try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

                    statement.setString(1, route.getName());

                    statement.executeUpdate();

                    try (ResultSet keys = statement.getGeneratedKeys()) {

                        if (!keys.next()) {
                            throw new SQLException("Failed to retrieve route ID");
                        }

                        generatedId = keys.getInt(1);
                    }
                }

                insertRouteStops(connection, generatedId, route.getStops());

                connection.commit();

                return generatedId;

            } catch (SQLException exception) {

                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    exception.addSuppressed(rollbackException);
                }

                throw exception;

            } finally {
                connection.setAutoCommit(originalAutoCommit);
            }
        }
    }

    // Update an existing route and replace its stop relationships
    public boolean update(Route route) throws SQLException {

        Objects.requireNonNull(route, "Route cannot be null.");

        if (route.getId() <= 0) {
            throw new IllegalArgumentException(
                    "Existing route must have a positive ID."
            );
        }

        validateStops(route.getStops());

        String updateSql = "UPDATE routes SET name = ? WHERE id = ?";

        String deleteSql = "DELETE FROM route_stops WHERE route_id = ?";

        Connection connection = database.getConnection();

        synchronized (connection) {

            boolean originalAutoCommit = connection.getAutoCommit();

            connection.setAutoCommit(false);

            try {

                int updated;

                try (PreparedStatement statement = connection.prepareStatement(updateSql)) {

                    statement.setString(1, route.getName());
                    statement.setInt(2, route.getId());

                    updated = statement.executeUpdate();
                }

                if (updated == 0) {
                    connection.rollback();
                    return false;
                }

                try (PreparedStatement statement = connection.prepareStatement(deleteSql)) {

                    statement.setInt(1, route.getId());
                    statement.executeUpdate();
                }

                insertRouteStops(
                        connection, route.getId(), route.getStops()
                );

                connection.commit();

                return true;

            } catch (SQLException exception) {

                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    exception.addSuppressed(rollbackException);
                }

                throw exception;

            } finally {
                connection.setAutoCommit(originalAutoCommit);
            }
        }
    }

    // Inserts the ordered stop relationships
    private void insertRouteStops(
            Connection connection,
            int routeId,
            List<Stop> stops) throws SQLException {

        String sql =
                "INSERT INTO route_stops (route_id, stop_id, seq) " +
                "VALUES (?, ?, ?)";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            for (int i = 0; i < stops.size(); i++) {

                statement.setInt(1, routeId);
                statement.setInt(2, stops.get(i).getId());
                statement.setInt(3, i + 1);

                statement.addBatch();
            }

            if (!stops.isEmpty()) {
                statement.executeBatch();
            }
        }
    }

    // Check that all stops already exist in the database
    private void validateStops(List<Stop> stops) {

        for (Stop stop : stops) {

            if (stop == null || stop.getId() <= 0) {
                throw new IllegalArgumentException(
                        "Routes must contain existing stops."
                );
            }
        }
    }

    // Delete a route. Its stop relationships are deleted automatically.
    @Override
    public boolean delete(int id) throws SQLException {

        String sql = "DELETE FROM routes WHERE id = ?";

        Connection connection = database.getConnection();

        synchronized (connection) {

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, id);

                return statement.executeUpdate() > 0;
            }
        }
    }
}
