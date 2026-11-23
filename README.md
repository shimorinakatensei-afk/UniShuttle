# UniShuttle

Real-time university shuttle tracking system built with Java.

UniShuttle is a client-server application. Students see shuttle positions on a map with an estimated arrival time (ETA) for each stop. Drivers run a trip that sends the bus position to the server, and administrators manage buses, stops and routes.

**Project status:** Planning finished, implementation starting. The scope, classes and protocol below follow the team project plan. Items still to confirm with the professor are listed under [Decisions to confirm](#decisions-to-confirm).

## Features

- One server that several clients connect to over TCP sockets.
- One JavaFX client app. After login, the user's role decides the screen: student, driver or admin.
- **Student screen:** a map drawn on a JavaFX `Canvas` (route lines, stops, bus dots) and a list of stops with a rough ETA.
- **Driver screen:** pick a bus and a route, press Start, and a simulator thread moves the bus along the route, sending its position every 2 seconds.
- **Admin screen:** add, edit and delete buses, stops and routes in tables.
- Data stored in an embedded H2 database through JDBC.
- A bus with no update for 30 seconds is shown as offline (grey on the map).

### Out of scope (future work)

- Real GPS devices (positions come from a simulator).
- GPS error correction (map matching, Kalman filtering).
- Buffering and reconnection during network outages.
- ETA based on measured speed or traffic (the current ETA assumes 30 km/h).
- Web or mobile clients.

Simulated positions are not evidence of real-world GPS accuracy. Real device updates would need separate testing before any operational use.

## User roles

| Role | What they can do |
|---|---|
| Student | View routes, stops, live bus positions and ETAs |
| Driver | Choose a bus and route, start and stop a trip |
| Administrator | Add and delete buses, stops and routes |

## Architecture

```
Student ┐
Driver  ┼── JavaFX client ── TCP, one text line per command ── Java server ── JDBC ── H2 database
Admin   ┘   (Connection +                                      (one thread
             reader thread)                                      per client)
```

The server owns the application state. Clients send commands; the server validates them, reads or writes the database, and broadcasts each bus position to every connected client.

On the client, only one thread reads the socket: the reader thread inside `Connection`. It passes `POS` and `OFFLINE` lines to listeners (Observer pattern) and puts every other line into a queue, where the screen that sent the request picks up its reply. All UI updates go through `Platform.runLater`.

### How one bus position travels

1. `DriverController.onStart()` starts a `Simulator` thread.
2. Every 2 seconds the simulator calls `GeoUtils.moveTowards(...)` and sends `POS;3;41.31;69.27`.
3. On the server, that driver's `ClientHandler` reads the line and passes it to `handlePosition()`.
4. `handlePosition()` checks the user is a driver, builds a `BusPosition` and calls `ServerState.updatePosition()`.
5. `ServerState.broadcast()` sends the line to every connected client.
6. On each student's machine, `Connection.readLoop()` sees `POS` and notifies every `PositionListener`.
7. `StudentController.onPosition()` moves the dot on `MapCanvas` and refreshes the ETAs.
8. If the driver closes the app, `OfflineChecker` finds no update for 30 seconds and broadcasts `OFFLINE;3`. The dot turns grey.

### Text protocol

One line per command, fields separated by `;`.

| Command | Sent by | Server reply / action |
|---|---|---|
| `LOGIN;user;pass` | anyone | `OK;role` or `ERR;message` |
| `ROUTES` | anyone | one `ROUTE;id;name;lat,lon lat,lon ...` line per route, then `END` |
| `STOPS;routeId` | anyone | one `STOP;id;name;lat;lon` line per stop, then `END` |
| `BUSES` | driver, admin | one `BUS;id;plate;capacity` line per bus, then `END` |
| `POS;busId;lat;lon` | driver, every 2 s | saves the latest position and sends the same line to every client |
| `OFFLINE;busId` | server | sent when a bus has been silent for 30 s |
| `ADD_BUS;plate;capacity`, `DEL_BUS;id` (same for stops and routes) | admin | `OK` or `ERR;message` |

### Database tables

`users(id, username, password_hash, role)`, `buses(id, plate, capacity)`, `stops(id, name, lat, lon)`, `routes(id, name)`, `route_stops(route_id, stop_id, seq)`.

`seed.sql` fills them with 2 routes, 6 stops, 3 buses and one user per role. Passwords are stored as SHA-256 hashes, never as plain text.

### Design patterns

- **Singleton:** `Database.getInstance()` holds the one JDBC connection.
- **Factory:** `UserFactory.create(role, id, username)` returns a `Student`, `Driver` or `Admin`.
- **Observer:** `Connection` notifies `PositionListener`s when a `POS` or `OFFLINE` line arrives; the student screen is one listener.
- **Strategy (optional):** an `EtaCalculator` interface with one simple implementation (distance ÷ 30 km/h).

## Technology

| Area | Choice |
|---|---|
| Language | Java 21 (confirm the course JDK requirement) |
| GUI | JavaFX with FXML |
| Networking | `java.net.Socket` / `ServerSocket`, plain text lines |
| Database | H2 (embedded) via JDBC |
| Build | Maven |
| Tests | JUnit 5 |
| Map | Drawn by hand on a JavaFX `Canvas`, so no internet connection is needed |

## Project structure

```
UniShuttle/
├── docs/
│   ├── requirements/
│   ├── architecture/        UML class diagram, design notes
│   └── meeting-notes/
├── src/
│   ├── main/
│   │   ├── java/com/unishuttle/
│   │   │   ├── model/       User, Student, Driver, Admin, Role, UserFactory,
│   │   │   │                Bus, Stop, Route, BusPosition
│   │   │   ├── util/        GeoUtils, Protocol
│   │   │   ├── exception/   LoginException, InvalidCommandException
│   │   │   ├── server/      ServerMain, ServerState, ClientHandler, OfflineChecker
│   │   │   │   └── db/      Database, Repository<T>, BusDao, StopDao, RouteDao, UserDao
│   │   │   └── client/      ClientMain, Connection, PositionListener, MapCanvas, Simulator
│   │   │       └── screens/ LoginController, StudentController,
│   │   │                    DriverController, AdminController
│   │   └── resources/
│   │       ├── fxml/        login.fxml, student.fxml, driver.fxml, admin.fxml
│   │       ├── css/
│   │       ├── schema.sql
│   │       └── seed.sql
│   └── test/java/com/unishuttle/
└── pom.xml
```

## Setup and running

The Maven project and entry points are being added in phase 1. These are the intended steps; update them once `pom.xml` is in place.

**Requirements:** JDK 21 and Maven 3.9 or newer. JavaFX and H2 are downloaded by Maven.

```bash
# 1. Build and run the tests
mvn clean verify

# 2. Start the server (creates ./data/unishuttle on first run and loads seed.sql)
mvn exec:java -Dexec.mainClass=com.unishuttle.server.ServerMain

# 3. In another terminal, start a client (repeat to open several clients)
mvn javafx:run
```

The server listens on port 5050. To reset the data, stop the server and delete the `data/` folder.

## User guide

1. **Log in** with one of the accounts created by `seed.sql` (one per role).
2. **Driver:** choose a bus and a route, then press **Start**. The status label shows the last position sent. Press **Stop** to end the trip.
3. **Student:** the map shows every route, stop and active bus. Choose a route to see the ETA for each of its stops. A grey dot means the bus has sent no update for 30 seconds.
4. **Admin:** use the Buses, Stops and Routes tabs to add or delete entries. Deleting asks for confirmation.

**Demo script (about 3 minutes):** start the server → admin adds a stop → driver starts a trip → student sees the bus move and the ETA change → close the driver app and show the bus go offline after 30 seconds.

## Team and division of work

| Member | Responsibilities |
|---|---|
| Together | Model classes and protocol, repository setup, reviewing each other's pull requests |
| Member A | Model classes, utilities and exceptions; database and DAOs; server, broadcasting and offline timer; admin screen; tests for these |
| Member B | Client `Connection`; login, student and driver screens; `MapCanvas`; `Simulator`; tests for these |

Fill in names and GitHub usernames here.

### Workflow

- Keep `main` working and reviewable.
- Use focused branches such as `feature/connection` or `feature/student-map`.
- Open a pull request for each change and have the other member review it.
- Use GitHub Issues for tasks, bugs and decisions.
- Agree on model classes and protocol changes before implementing them separately.
- Until the server and client are both ready, test the server with `nc localhost 5050` and the client screens with a fake `Connection` that replays `POS` lines.
- Never commit passwords, API keys, private credentials or real student or driver data.

## Decisions to confirm

With the professor:

- Required Java/JDK version.
- Whether H2 is acceptable as the database.
- Whether a JavaFX-only client is acceptable, or some screen must use Swing (if so, only the admin screen would move to Swing).
- Whether a simulated bus is acceptable instead of real GPS.
- Which campus routes, stops and sample data may be used.

Within the team (protocol details):

- Whether the login reply should also carry the user id and username (`OK;role;id;username`), since `UserFactory.create` needs them.
- How the client handles an `ERR` reply that no request was waiting for (for example, a rejected `POS`).
- Whether each model class gets a `fromCommand()` parser, so the driver and admin screens share one parsing method.

## References and libraries

**Libraries**

- OpenJFX (JavaFX): https://openjfx.io
- H2 Database Engine: https://www.h2database.com
- JUnit 5: https://junit.org/junit5
- Apache Maven: https://maven.apache.org

**Background reading**

- Cerf, V., et al. (2007). *Delay-tolerant networking architecture* (RFC 4838). https://www.rfc-editor.org/rfc/rfc4838.html
- Google Transit. (n.d.). *GTFS Realtime best practices*. https://github.com/google/transit/blob/master/gtfs-realtime/best-practices/best-practices.md
- GPS.gov. (n.d.). *GPS accuracy*. https://www.gps.gov/gps-accuracy
- Pink, O., & Hummel, B. (2008). A statistical approach to map matching using road network geometry, topology and vehicular motion constraints. *Proceedings of the 11th International IEEE Conference on Intelligent Transportation Systems*, 862–867.

## License

No license has been selected. Until the team decides otherwise, treat the repository as a private course project.
