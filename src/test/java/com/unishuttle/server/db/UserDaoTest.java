
package com.unishuttle.server.db;

import com.unishuttle.model.Admin;
import com.unishuttle.model.Student;
import com.unishuttle.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UserDaoTest {

    private Database database;
    private UserDao userDao;

    @BeforeEach
    void setUp() throws Exception {

        String databaseName = "user_test_" + UUID.randomUUID();

        database = new Database(
                "jdbc:h2:mem:" + databaseName
        );

        database.initialize();

        userDao = new UserDao(database);
    }

    @AfterEach
    void tearDown() throws SQLException {
        database.close();
    }

    // Retrieve all users.
    @Test
    void shouldRetrieveAllUsers() throws SQLException {

        List<User> users = userDao.findAll();

        assertEquals(3, users.size());
    }

    // Find a user by ID.
    @Test
    void shouldFindUserById() throws SQLException {

        Optional<User> result = userDao.findById(1);

        assertTrue(result.isPresent());
        assertInstanceOf(Student.class, result.get());
        assertEquals("student1", result.get().getUsername());
    }

    // Find a user by username.
    @Test
    void shouldFindUserByUsername() throws SQLException {

        Optional<User> result =
                userDao.findByUsername("driver1");

        assertTrue(result.isPresent());
        assertEquals("DRIVER", result.get().getRole());
    }

    // Create a new user and authenticate successfully.
    @Test
    void shouldCreateUserAndAuthenticate() throws SQLException {

        int generatedId = userDao.createUser(
                "newstudent",
                "password123",
                "STUDENT"
        );

        assertTrue(generatedId > 0);

        Optional<User> result = userDao.authenticate(
                "newstudent",
                "password123"
        );

        assertTrue(result.isPresent());
        assertInstanceOf(Student.class, result.get());
        assertEquals(generatedId, result.get().getId());
    }

    // Reject an incorrect password.
    @Test
    void shouldRejectIncorrectPassword() throws SQLException {

        Optional<User> result = userDao.authenticate(
                "student1",
                "wrongpassword"
        );

        assertTrue(result.isEmpty());
    }

    // Update an existing user.
    @Test
    void shouldUpdateExistingUser() throws SQLException {

        User updatedUser = new Student(
                1,
                "updatedstudent"
        );

        assertEquals(1, userDao.save(updatedUser));

        Optional<User> result =
                userDao.findById(1);

        assertTrue(result.isPresent());
        assertEquals(
                "updatedstudent",
                result.get().getUsername()
        );
    }

    // Delete an existing user.
    @Test
    void shouldDeleteUser() throws SQLException {

        assertTrue(userDao.delete(1));

        assertTrue(userDao.findById(1).isEmpty());
    }

    // Return empty when username does not exist.
    @Test
    void shouldReturnEmptyForUnknownUsername()
            throws SQLException {

        Optional<User> result =
                userDao.findByUsername("unknown_user");

        assertTrue(result.isEmpty());
    }
}
