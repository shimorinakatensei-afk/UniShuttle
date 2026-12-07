-- UniShuttle Sample Database Data


-- 1. USERS
-- Demo passwords:
-- student1 / student123
-- driver1  / driver123
-- admin1   / admin123

-- Passwords are stored as SHA-256 hashes.

INSERT INTO users (username, password_hash, role)
VALUES
('student1',
 '703b0a3d6ad75b649a28adde7d83c6251da457549263bc7ff45ec709b0a8448b',
 'STUDENT');

INSERT INTO users (username, password_hash, role)
VALUES
('driver1',
 '494d022492052a06f8f81949639a1d148c1051fa3d4e4688fbd96efe649cd382',
 'DRIVER');

INSERT INTO users (username, password_hash, role)
VALUES
('admin1',
 '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9',
 'ADMIN');


-- BUSES

INSERT INTO buses (plate, capacity)
VALUES ('01 A 001 AA', 30);

INSERT INTO buses (plate, capacity)
VALUES ('01 A 002 AA', 35);

INSERT INTO buses (plate, capacity)
VALUES ('01 A 003 AA', 25);


-- STOPS

INSERT INTO stops (name, lat, lon)
VALUES ('Campus Main Gate', 41.3380, 69.3340);

INSERT INTO stops (name, lat, lon)
VALUES ('Main Building', 41.3385, 69.3348);

INSERT INTO stops (name, lat, lon)
VALUES ('University Library', 41.3390, 69.3356);

INSERT INTO stops (name, lat, lon)
VALUES ('Student Dormitory', 41.3372, 69.3350);

INSERT INTO stops (name, lat, lon)
VALUES ('Sports Complex', 41.3366, 69.3342);

INSERT INTO stops (name, lat, lon)
VALUES ('Metro Station', 41.3376, 69.3332);


-- 4. ROUTES

INSERT INTO routes (name)
VALUES ('Route A - Campus Loop');

INSERT INTO routes (name)
VALUES ('Route B - Dormitory Route');


-- ROUTE_STOPS
-- Route A: Stops 1 -> 2 -> 3 -> 4
-- Route B: Stops 4 -> 5 -> 6

INSERT INTO route_stops (route_id, stop_id, seq)
VALUES (1, 1, 1);

INSERT INTO route_stops (route_id, stop_id, seq)
VALUES (1, 2, 2);

INSERT INTO route_stops (route_id, stop_id, seq)
VALUES (1, 3, 3);

INSERT INTO route_stops (route_id, stop_id, seq)
VALUES (1, 4, 4);

INSERT INTO route_stops (route_id, stop_id, seq)
VALUES (2, 4, 1);

INSERT INTO route_stops (route_id, stop_id, seq)
VALUES (2, 5, 2);

INSERT INTO route_stops (route_id, stop_id, seq)
VALUES (2, 6, 3);