# UniShuttle

**Real-time university shuttle tracking system** built with Java.

UniShuttle is a client-server application intended to help students see university shuttle locations and estimated arrival times, while allowing drivers to transmit vehicle positions and administrators to manage buses, routes, and stops.

> **Project status:** Initial planning. Features and technology choices are provisional until agreed by the team and confirmed against the course requirements.

## Goals

- Show active university shuttles on an interactive map.
- Receive and distribute vehicle-location updates in near real time.
- Display routes, stops, vehicle status, and estimated arrival times (ETA).
- Provide separate student, driver, and administrator workflows.
- Persist core data and (where appropriate) journey/location history.

## Proposed user roles

| Role | Main capabilities |
| --- | --- |
| Student | View buses, routes, stops, status, and ETAs |
| Driver | Select an assigned bus, start/end a trip, transmit location |
| Administrator | Manage buses, drivers, routes, stops, and trip information |

## Proposed architecture

```text
Student JavaFX client ─┐
Driver JavaFX client ──┼── TCP/JSON ── Java server ── JDBC ── SQLite
Admin JavaFX client ───┘                  │
                                         └── broadcasts validated
                                             location updates
```

The central server owns the authoritative application state. Clients send requests or updates to the server; the server validates them, persists relevant data, and distributes updates to subscribed clients.

## Proposed technology stack

These are starting proposals, not final commitments:

| Area | Proposal |
| --- | --- |
| Language | Java 21 (confirm course JDK requirement) |
| Desktop GUI | JavaFX |
| Networking | Java `Socket` / `ServerSocket` |
| Message format | JSON (Jackson) |
| Database | SQLite via JDBC |
| Build | Maven |
| Tests | JUnit 5 |
| Map | Leaflet + OpenStreetMap embedded in JavaFX `WebView` |

Use the course-required technologies if they differ. Keep the first implementation deliberately small.

## MVP scope

1. Start a Java server and connect multiple clients.
2. Define a small, documented JSON message protocol.
3. Simulate one bus moving along a predefined route.
4. Send timestamped latitude/longitude updates from a driver/simulator client.
5. Broadcast the latest bus position to student clients.
6. Display the simulated bus and route in a JavaFX map view.
7. Handle disconnects and mark old location data as stale/offline.

## Later enhancements

- Multiple buses and routes.
- ETA calculation using route distance and measured speed.
- Driver/admin authentication and role-based permissions.
- Persistent buses, drivers, routes, stops, and trip history.
- GPS smoothing (for example, a Kalman filter) after collecting sample data.
- Road/route map matching and analytics.
- Reconnection and buffering for intermittent connectivity.

Do not treat simulated GPS as evidence of real-world GPS accuracy. Test real device updates separately before claiming operational readiness.

## Repository layout (target)

```text
UniShuttle/
├── docs/
│   ├── requirements/
│   ├── architecture/
│   └── meeting-notes/
├── src/
│   ├── main/
│   │   ├── java/com/unishuttle/
│   │   │   ├── client/
│   │   │   ├── server/
│   │   │   ├── model/
│   │   │   ├── network/
│   │   │   ├── database/
│   │   │   ├── service/
│   │   │   └── ui/
│   │   └── resources/
│   │       ├── fxml/
│   │       ├── css/
│   │       └── map/
│   └── test/
└── pom.xml
```

This is a proposed structure; adapt it as the team settles module boundaries.

## Team workflow

- Keep `main` in a working, reviewable state.
- Create focused branches such as `feature/gps-simulator` or `feature/student-map`.
- Open pull requests for changes and have another teammate review them.
- Use GitHub Issues for tasks, bugs, and decisions.
- Agree on interfaces and message schemas before parallel implementation.
- Never commit passwords, API keys, private credentials, or real student/driver personal data.

## Getting started

The codebase is at the planning stage. The Maven project and runnable client/server entry points will be added after the team confirms the course constraints and MVP.

## Decisions to confirm

- Required Java/JDK version and GUI framework.
- Team size and member GitHub usernames.
- Whether raw Java sockets are mandatory or another networking framework is permitted.
- Whether the final deliverable must be desktop-only or may include a web/mobile client.
- Whether real GPS hardware is expected, or a simulator is acceptable for the demonstration.
- What campus routes/stops and sample data may be used.

## License

No license has been selected yet. Until the team decides otherwise, treat the repository as a private course project.
