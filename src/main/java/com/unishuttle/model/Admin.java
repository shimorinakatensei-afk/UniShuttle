package com.unishuttle.model;

// For an administrator of the UniShuttle system
public class Admin extends User {



    // Constructor
    public Admin(int id, String username) {
        super(id, username);
    }

    // Returns the user's role
    
    @Override
    public String getRole() {
        return "ADMIN";
    }
}