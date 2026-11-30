package com.unishuttle.server.db;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;


public interface Repository<T> {

    // Retrieve all records
    List<T> findAll() throws SQLException;

    // Find a record using ID
    Optional<T> findById(int id) throws SQLException;

    // Insert a new record
    int save(T entity) throws SQLException;

    // Delete a record using ID
    boolean delete(int id) throws SQLException;
}