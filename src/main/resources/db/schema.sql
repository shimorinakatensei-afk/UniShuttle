-- Users table
CREATE TABLE IF NOT EXISTS users (
    id INT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash CHAR(64) NOT NULL,
    role VARCHAR(20) NOT NULL
        CHECK (role IN ('STUDENT', 'DRIVER', 'ADMIN'))
);

-- Buses table
CREATE TABLE IF NOT EXISTS buses (
    id INT PRIMARY KEY AUTO_INCREMENT,
    plate VARCHAR(20) NOT NULL UNIQUE,
    capacity INT NOT NULL CHECK (capacity > 0)
);

-- Stops table
CREATE TABLE IF NOT EXISTS stops (
    id INT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    lat DOUBLE NOT NULL CHECK (lat BETWEEN -90 AND 90),
    lon DOUBLE NOT NULL CHECK (lon BETWEEN -180 AND 180)
);

-- Routes table
CREATE TABLE IF NOT EXISTS routes (
    id INT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL UNIQUE
);

-- Relationship between routes and stops
CREATE TABLE IF NOT EXISTS route_stops (
    route_id INT NOT NULL,
    stop_id INT NOT NULL,
    seq INT NOT NULL CHECK (seq > 0),

    PRIMARY KEY (route_id, stop_id),
    UNIQUE (route_id, seq),

    FOREIGN KEY (route_id)
        REFERENCES routes(id) ON DELETE CASCADE,

    FOREIGN KEY (stop_id)
        REFERENCES stops(id) ON DELETE CASCADE
);