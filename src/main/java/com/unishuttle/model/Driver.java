package com.unishuttle.model;


// For a driver who is using the UniShuttle application
public class Driver extends User {

    // Constructor
    public Driver(int id, String username) {
        super(id, username);
    }

    // Returns the user's role
    @Override
    public String getRole() {
        return "DRIVER";
    }
}