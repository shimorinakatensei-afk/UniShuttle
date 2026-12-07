
package com.unishuttle.server.db;

import com.unishuttle.model.Route;
import com.unishuttle.model.Stop;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RouteDaoTest {

    private Database database;
    private RouteDao routeDao;

    @BeforeEach
    void setUp() throws Exception {

        String databaseName = "route_test_" + UUID.randomUUID();

        database = new Database(
                "jdbc:h2:mem:" + databaseName
        );

        database.initialize();

        routeDao = new RouteDao(database);
    }

    @AfterEach
    void tearDown() throws SQLException {
        database.close();
    }

    // Retrieve all routes.
    @Test
    void shouldRetrieveAllRoutes() throws SQLException {

        List<Route> routes = routeDao.findAll();

        assertEquals(2, routes.size());

        assertEquals(
                "Route A - Campus Loop",
                routes.get(0).getName()
        );
    }

    // Find a route and verify its stops are ordered correctly.
    @Test
    void shouldFindRouteWithOrderedStops() throws SQLException {

        Optional<Route> result = routeDao.findById(1);

        assertTrue(result.isPresent());

        Route route = result.get();

        assertEquals("Route A - Campus Loop", route.getName());

        List<Stop> stops = route.getStops();

        assertEquals(4, stops.size());

        assertEquals(1, stops.get(0).getId());
        assertEquals(2, stops.get(1).getId());
        assertEquals(3, stops.get(2).getId());
        assertEquals(4, stops.get(3).getId());
    }

    // Insert a new route.
    @Test
    void shouldSaveNewRoute() throws SQLException {

        Route route = new Route(
                0,
                "Test Route",
                List.of(
                        new Stop(5, "Sports Complex", 41.3366, 69.3342),
                        new Stop(2, "Main Building", 41.3385, 69.3348),
                        new Stop(6, "Metro Station", 41.3376, 69.3332)
                )
        );

        int generatedId = routeDao.save(route);

        assertTrue(generatedId > 0);

        Optional<Route> result =
                routeDao.findById(generatedId);

        assertTrue(result.isPresent());

        assertEquals("Test Route", result.get().getName());

        assertEquals(3, result.get().getStops().size());

        // Verify the original sequence is preserved.
        assertEquals(
                List.of(5, 2, 6),
                result.get().getStops()
                        .stream()
                        .map(Stop::getId)
                        .toList()
        );
    }

    // Update a route and replace its stops.
    @Test
    void shouldUpdateExistingRoute() throws SQLException {

        Route updatedRoute = new Route(
                1,
                "Updated Campus Loop",
                List.of(
                        new Stop(3, "University Library", 41.3390, 69.3356),
                        new Stop(1, "Campus Main Gate", 41.3380, 69.3340),
                        new Stop(5, "Sports Complex", 41.3366, 69.3342)
                )
        );

        assertTrue(routeDao.update(updatedRoute));

        Optional<Route> result = routeDao.findById(1);

        assertTrue(result.isPresent());

        assertEquals("Updated Campus Loop", result.get().getName());

        assertEquals(
                List.of(3, 1, 5),
                result.get().getStops()
                        .stream()
                        .map(Stop::getId)
                        .toList()
        );
    }

    // Delete a route and verify its relationships are deleted.
    @Test
    void shouldDeleteRoute() throws SQLException {

        assertTrue(routeDao.delete(1));

        assertFalse(routeDao.findById(1).isPresent());

        assertEquals(0, countRouteStops(1));

        // Deleting a nonexistent route should return false.
        assertFalse(routeDao.delete(999));
    }

    private int countRouteStops(int routeId) throws SQLException {

        String sql =
                "SELECT COUNT(*) FROM route_stops WHERE route_id = ?";

        Connection connection = database.getConnection();

        try (var statement = connection.prepareStatement(sql)) {

            statement.setInt(1, routeId);

            try (ResultSet result = statement.executeQuery()) {

                result.next();

                return result.getInt(1);
            }
        }
    }
}
