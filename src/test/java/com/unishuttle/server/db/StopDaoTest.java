package com.unishuttle.server.db;

import com.unishuttle.model.Stop;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class StopDaoTest {

    private Database database;
    private StopDao stopDao;

    @BeforeEach
    void setUp() throws Exception {

        String databaseName = "stop_test_" + UUID.randomUUID();

        database = new Database(
                "jdbc:h2:mem:" + databaseName
        );

        database.initialize();

        stopDao = new StopDao(database);
    }

    @AfterEach
    void tearDown() throws SQLException {
        database.close();
    }

    @Test
    void shouldRetrieveAllStops() throws SQLException {

        List<Stop> stops = stopDao.findAll();

        assertEquals(6, stops.size());
    }

    @Test
    void shouldFindStopById() throws SQLException {

        Optional<Stop> result = stopDao.findById(1);

        assertTrue(result.isPresent());
        assertEquals("Campus Main Gate", result.get().getName());
    }

    @Test
    void shouldSaveNewStop() throws SQLException {

        Stop stop = new Stop(
                0,
                "Test Stop",
                41.3100,
                69.2800
        );

        int generatedId = stopDao.save(stop);

        assertTrue(generatedId > 0);

        Optional<Stop> result = stopDao.findById(generatedId);

        assertTrue(result.isPresent());
        assertEquals("Test Stop", result.get().getName());
    }

    @Test
    void shouldUpdateExistingStop() throws SQLException {

        Stop stop = new Stop(
                0,
                "Old Stop",
                41.3100,
                69.2800
        );

        int generatedId = stopDao.save(stop);

        Stop updatedStop = new Stop(
                generatedId,
                "Updated Stop",
                41.3200,
                69.2900
        );

        assertTrue(stopDao.update(updatedStop));

        Optional<Stop> result =
                stopDao.findById(generatedId);

        assertTrue(result.isPresent());
        assertEquals("Updated Stop", result.get().getName());
        assertEquals(41.3200, result.get().getLatitude(), 0.0001);
    }

    @Test
    void shouldDeleteStop() throws SQLException {

        Stop stop = new Stop(
                0,
                "Temporary Stop",
                41.3100,
                69.2800
        );

        int generatedId = stopDao.save(stop);

        assertTrue(stopDao.delete(generatedId));

        assertFalse(stopDao.findById(generatedId).isPresent());
    }
}