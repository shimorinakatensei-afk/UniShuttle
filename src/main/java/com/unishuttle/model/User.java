package com.unishuttle.model;

public abstract class User {

    private final int id;
    private final String username;

    // Constructor
    public User(int id, String username) {

        if (id <= 0) {
            throw new IllegalArgumentException("User ID must be positive.");
        }

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username cannot be empty.");
        }

        this.id = id;
        this.username = username.trim();
    }

    // Getters
    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    // Each user type provides its own role.
    public abstract String getRole();

    @Override
    public String toString() {
        return "User{" + "id: " + id + ", username: '" + username + '\'' + ", role: '" + getRole() + '\'' + '}';
    }
}