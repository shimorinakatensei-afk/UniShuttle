
package com.unishuttle.server.db;

import com.unishuttle.model.User;
import com.unishuttle.model.UserFactory;
import com.unishuttle.util.PasswordUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Handles database operations and authentication for users.
 */
public class UserDao implements Repository<User> {

    private final Database database;

    public UserDao() {
        this(Database.getInstance());
    }

    UserDao(Database database) {
        this.database = Objects.requireNonNull(database);
    }

    // Retrieve all users.
    @Override
    public List<User> findAll() throws SQLException {

        String sql =
                "SELECT id, username, role FROM users ORDER BY id";

        Connection connection = database.getConnection();

        synchronized (connection) {

            List<User> users = new ArrayList<>();

            try (PreparedStatement statement =
                         connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    users.add(mapUser(result));
                }
            }

            return users;
        }
    }

    // Find a user by ID.
    @Override
    public Optional<User> findById(int id) throws SQLException {

        String sql =
                "SELECT id, username, role FROM users WHERE id = ?";

        Connection connection = database.getConnection();

        synchronized (connection) {

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, id);

                try (ResultSet result = statement.executeQuery()) {

                    if (result.next()) {
                        return Optional.of(mapUser(result));
                    }
                }
            }
        }

        return Optional.empty();
    }

    // Find a user by username.
    public Optional<User> findByUsername(String username)
            throws SQLException {

        String sql =
                "SELECT id, username, role FROM users WHERE username = ?";

        Connection connection = database.getConnection();

        synchronized (connection) {

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(1, username);

                try (ResultSet result = statement.executeQuery()) {

                    if (result.next()) {
                        return Optional.of(mapUser(result));
                    }
                }
            }
        }

        return Optional.empty();
    }

    // Create a new account with a hashed password.
    public int createUser(
            String username, String password, String role)
            throws SQLException {

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "Username cannot be empty."
            );
        }

        String normalizedRole = role == null
                ? ""
                : role.trim().toUpperCase(Locale.ROOT);

        if (!List.of("STUDENT", "DRIVER", "ADMIN")
                .contains(normalizedRole)) {

            throw new IllegalArgumentException(
                    "Invalid user role."
            );
        }

        String passwordHash = PasswordUtils.hashPassword(password);

        String sql =
                "INSERT INTO users (username, password_hash, role) " +
                "VALUES (?, ?, ?)";

        Connection connection = database.getConnection();

        synchronized (connection) {

            try (PreparedStatement statement =
                         connection.prepareStatement(
                                 sql, Statement.RETURN_GENERATED_KEYS
                         )) {

                statement.setString(1, username.trim());
                statement.setString(2, passwordHash);
                statement.setString(3, normalizedRole);

                statement.executeUpdate();

                try (ResultSet keys = statement.getGeneratedKeys()) {

                    if (keys.next()) {
                        return keys.getInt(1);
                    }

                    throw new SQLException(
                            "Failed to retrieve generated user ID."
                    );
                }
            }
        }
    }

    // Authenticate a user using username and password.
    public Optional<User> authenticate(
            String username, String password)
            throws SQLException {

        if (username == null || username.isBlank()
                || password == null) {
            return Optional.empty();
        }

        String sql =
                "SELECT id, username, password_hash, role " +
                "FROM users WHERE username = ?";

        Connection connection = database.getConnection();

        synchronized (connection) {

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(1, username.trim());

                try (ResultSet result = statement.executeQuery()) {

                    if (result.next()) {

                        String storedHash =
                                result.getString("password_hash");

                        if (PasswordUtils.verifyPassword(
                                password, storedHash)) {

                            return Optional.of(mapUser(result));
                        }
                    }
                }
            }
        }

        return Optional.empty();
    }

    // Update an existing user's username and role.
    // Password changes are handled separately.
    @Override
    public int save(User user) throws SQLException {

        Objects.requireNonNull(user, "User cannot be null.");

        String sql =
                "UPDATE users SET username = ?, role = ? WHERE id = ?";

        Connection connection = database.getConnection();

        synchronized (connection) {

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(1, user.getUsername());
                statement.setString(2, user.getRole());
                statement.setInt(3, user.getId());

                int updated = statement.executeUpdate();

                if (updated == 0) {
                    throw new SQLException("User not found.");
                }

                return user.getId();
            }
        }
    }

    // Delete a user by ID.
    @Override
    public boolean delete(int id) throws SQLException {

        String sql = "DELETE FROM users WHERE id = ?";

        Connection connection = database.getConnection();

        synchronized (connection) {

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, id);

                return statement.executeUpdate() > 0;
            }
        }
    }

    // Converts a database record into the correct User object.
    private User mapUser(ResultSet result) throws SQLException {

        return UserFactory.create(
                result.getString("role"),
                result.getInt("id"),
                result.getString("username")
        );
    }
}
