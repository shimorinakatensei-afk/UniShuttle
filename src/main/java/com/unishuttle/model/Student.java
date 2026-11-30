package com.unishuttle.model;

// For a student who is using the UniShuttle application
public class Student extends User {

    // Constructor
    public Student(int id, String username) {
        super(id, username);
    }

    // Returns the user's role
    @Override
    public String getRole() {
        return "STUDENT";
    }
}