# UniShuttle — Initial Project Plan

## 1. Purpose

UniShuttle is a university shuttle tracking application. It will allow students to view shuttle locations and estimated arrivals, drivers to publish trip/location updates, and administrators to manage fleet and route information.

This plan is a working draft. Confirm requirements with the instructor and project team before treating proposed technologies or features as fixed.

## 2. Primary users

### Student
- View active buses on a map.
- Select a route or stop.
- See the last update time and bus status.
- View an estimated arrival time when sufficient data is available.

### Driver
- Select an assigned bus.
- Start and finish a trip.
- Send location updates while a trip is active.
- See whether the server connection is healthy.

### Administrator
- Manage buses, drivers, routes, and stops.
- Monitor active trips and stale/offline vehicles.
- Review basic trip history.

## 3. Minimum viable product (MVP)

The first demonstrable version should be deliberately limited:

1. A Java server accepts multiple client connections.
2. A documented JSON-over-TCP protocol supports connecting, identifying a client, and sending bus-location updates.
3. A simulator moves one bus along a small, predefined route.
4. The server validates and stores the latest location in memory.
5. Connected student clients receive broadcast updates.
6. A JavaFX student screen shows the bus position and last-update timestamp.
7. Disconnects and stale location updates are handled safely.

Database persistence, authentication, live device GPS, ETA prediction, and advanced filtering can follow once the end-to-end flow works.

## 4. Proposed architecture

```text
Driver / GPS simulator ─┐
Student JavaFX client ──┼── TCP connection + JSON messages ── Java server
Admin JavaFX client ────┘                                      │
                                                               ├── validation
                                                               ├── in-memory current state
                                                               └── SQLite persistence (later MVP stage)
```

The server is the source of truth. Clients do not update one another directly. The server validates incoming messages and distributes accepted location updates to interested clients.

## 5. Initial technology proposal

| Concern | Proposed choice | Notes |
| --- | --- | --- |
| Language | Java 21 | Confirm the JDK version required by the course. |
| GUI | JavaFX | Use FXML/CSS only if they suit the team's experience and course expectations. |
| Networking | `Socket` / `ServerSocket` | Good fit when the course expects low-level networking. |
| Wire format | JSON with Jackson | Define message types and validation before implementation. |
| Build | Maven | Keep dependencies and build reproducible. |
| Persistence | SQLite + JDBC | Add after the network flow is demonstrated. |
| Testing | JUnit 5 | Test protocol parsing, services, and ETA logic separately. |
| Map | Leaflet + OpenStreetMap in JavaFX `WebView` | Confirm internet/map-tile availability for the demo. |

If the instructor requires another stack, follow the course requirement.

## 6. First protocol draft

Use one JSON object per line (newline-delimited JSON) over a persistent TCP connection. Each message should have a `type` field and a protocol version.

Example driver update:

```json
{
  "version": 1,
  "type": "LOCATION_UPDATE",
  "busId": "BUS-01",
  "latitude": 41.3111,
  "longitude": 69.2797,
  "speedKph": 24.5,
  "recordedAt": "2026-11-17T09:00:00Z"
}
```

Example student subscription:

```json
{
  "version": 1,
  "type": "SUBSCRIBE",
  "routeId": "ROUTE-A"
}
```

These are illustrative examples, not a finalized API contract. Agree on required fields, validation rules, error responses, and timestamps in the protocol-design task.

## 7. Milestones

### Milestone 0 — Requirements and design
- Confirm course constraints and grading requirements.
- Agree on MVP and user roles.
- Draw a system context diagram and component diagram.
- Agree on protocol messages and ownership of modules.

### Milestone 1 — Networking proof of concept
- Start the server.
- Connect at least two clients.
- Exchange framed messages.
- Handle malformed input and client disconnection.

### Milestone 2 — Simulated location pipeline
- Define a route with ordered coordinates.
- Simulate a bus moving along it.
- Validate and broadcast location updates.
- Display update age and connection status.

### Milestone 3 — GUI and map
- Build JavaFX application shell.
- Embed the map.
- Display bus markers and route/stops.
- Update markers without restarting or refreshing the screen.

### Milestone 4 — Persistence and ETA
- Add SQLite schema and JDBC repository layer.
- Persist buses, routes, stops, trips, and location history as appropriate.
- Implement a baseline ETA estimate and show when it is unavailable.

### Milestone 5 — Reliability, testing, and demo
- Add reconnection and stale-data handling.
- Test multiple simultaneous clients.
- Document setup and demo steps.
- Prepare a repeatable multi-client demonstration.

## 8. Key quality and safety requirements

- Never commit passwords, API keys, or private credentials.
- Do not use real student/driver personal data in test fixtures.
- Validate coordinates, timestamps, message size, and client permissions.
- Identify stale data explicitly; do not present an old location as live.
- Keep UI updates on the JavaFX Application Thread.
- Avoid doing blocking socket reads on the JavaFX Application Thread.
- Keep networking, domain logic, persistence, and UI responsibilities separate.
- Add tests for protocol parsing, concurrent clients, and ETA calculations.

## 9. Team workflow

- Protect `main` conceptually as the stable integration branch.
- Use short-lived branches such as `feature/tcp-server` and `feature/gps-simulator`.
- Open pull requests for review before merging.
- Use issues for decisions, features, and bugs; keep each issue small enough to complete.
- Agree on interfaces and shared model classes before splitting work.
- Add setup and test instructions to the README as the implementation evolves.

## 10. Decisions the team must confirm

- Team members and each person's responsibilities.
- Java/JDK version mandated by the course.
- Whether JavaFX and raw sockets are required or merely suggested.
- Whether the final application must be desktop-only.
- Whether a simulated GPS source is acceptable for the final demonstration.
- Which university routes/stops can be used as sample data.
- Whether hosting on a remote server is required, or a local network demo is sufficient.
