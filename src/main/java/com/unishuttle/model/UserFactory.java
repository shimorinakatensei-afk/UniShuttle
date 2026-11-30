package com.unishuttle.model;


public class UserFactory {

    // Private constructor prevents unnecessary instances.
    private UserFactory() {
    }

    // Creates the appropriate User based on the role.
    public static User create(
            String role,
            int id,
            String username) {

        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException(
                    "User role cannot be empty."
            );
        }

        switch (role.trim().toUpperCase()) {

            case "STUDENT":
                return new Student(id, username);

            case "DRIVER":
                return new Driver(id, username);

            case "ADMIN":
                return new Admin(id, username);

            default:
                throw new IllegalArgumentException(
                        "Unknown user role: " + role
                );
        }
    }
}