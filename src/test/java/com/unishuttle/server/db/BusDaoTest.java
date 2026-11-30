package com.unishuttle.server.db;

import com.unishuttle.model.Bus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class BusDaoTest {

    private Database database;
    private BusDao busDao;

    @BeforeEach
    void setUp() throws Exception {

        String databaseName = "bus_test_" + UUID.randomUUID();

        database = new Database(
                "jdbc:h2:mem:" + databaseName
        );

        database.initialize();

        busDao = new BusDao(database);
    }

    @AfterEach
    void tearDown() throws SQLException {
        database.close();
    }

    @Test
    void shouldRetrieveAllBuses() throws SQLException {

        List<Bus> buses = busDao.findAll();

        assertEquals(3, buses.size());
    }

    @Test
    void shouldFindBusById() throws SQLException {

        Optional<Bus> result = busDao.findById(1);

        assertTrue(result.isPresent());
        assertEquals("01 A 001 AA", result.get().getPlate());
        assertEquals(30, result.get().getCapacity());
    }

    @Test
    void shouldSaveNewBus() throws SQLException {

        Bus bus = new Bus(0, "TEST 001", 40);

        int generatedId = busDao.save(bus);

        assertTrue(generatedId > 0);

        Optional<Bus> result = busDao.findById(generatedId);

        assertTrue(result.isPresent());
        assertEquals("TEST 001", result.get().getPlate());
    }

    @Test
    void shouldUpdateExistingBus() throws SQLException {

        Bus bus = new Bus(0, "TEST 002", 35);

        int generatedId = busDao.save(bus);

        Bus updatedBus = new Bus(
                generatedId, "TEST 003", 45
        );

        assertTrue(busDao.update(updatedBus));

        Optional<Bus> result = busDao.findById(generatedId);

        assertTrue(result.isPresent());
        assertEquals("TEST 003", result.get().getPlate());
        assertEquals(45, result.get().getCapacity());
    }

    @Test
    void shouldDeleteBus() throws SQLException {

        Bus bus = new Bus(0, "TEST 004", 25);

        int generatedId = busDao.save(bus);

        assertTrue(busDao.delete(generatedId));

        assertFalse(busDao.findById(generatedId).isPresent());
    }
}