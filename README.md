# FleetPulse

FleetPulse tracks a live fleet. Dispatchers register vehicles, post GPS pings, and draw geofences. Dispatchers and viewers can list vehicles, ask which vehicles are nearest to a point, and read open alerts. Each accepted ping is also pushed to subscribers on a STOMP topic.

## What a ping does

`POST /api/v1/vehicles/{vehicleCode}/pings` accepts a latitude, longitude, speed in kilometres per hour, heading in degrees, and an optional `recordedAt` instant. Latitude must be between -90 and 90 and longitude between -180 and 180; anything outside that range is rejected with HTTP 422. An unknown `vehicleCode` is HTTP 404.

When the ping is valid, FleetPulse stores it, moves the vehicle to that point, sets the vehicle status to `ON_ROUTE`, and updates `lastPingAt`. It then compares the point with every geofence. After the write, it publishes a `PingBroadcast`. A listener sends that broadcast to the STOMP topic `/topic/fleet` after the unit of work commits (immediately when no transaction is active, which is the case on a standalone MongoDB).

## Geofence rule

A geofence has a name, a center point, and `radiusMeters`. Distance is the haversine distance in meters between the ping and the center. The vehicle is outside when that distance is greater than `radiusMeters`. A distance equal to the radius counts as inside.

FleetPulse remembers whether the vehicle was inside each fence in a `VehicleFenceState` document (`vehicleCode`, `fenceName`, `isInside`). It raises one alert when the last known position was inside, or when there was no previous reading, and the new ping is outside. A later ping that is still outside the same fence does not raise another alert. Coming back inside clears the outside state, so a later exit can raise a new alert. Alerts stay in the list returned by `GET /api/v1/alerts`.

## Run MongoDB

From this directory:

```bash
docker compose up -d
```

Compose starts MongoDB 7 and publishes it on host port **27018** (container port 27017). The application connects with:

```text
mongodb://localhost:27018/fleetpulse
```

## Run the application

Java 25 is required.

```bash
./mvnw spring-boot:run
```

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

The API listens on port 8091. Health is public at `/actuator/health`. Swagger UI is public at `/swagger-ui.html`. A small static page at `/` names the websocket topic. The API itself requires HTTP Basic authentication and does not use sessions or CSRF.

| User | Password | Role | Access |
| --- | --- | --- | --- |
| dispatcher | dispatcher-secret | ROLE_DISPATCHER | Read and write |
| viewer | viewer-secret | ROLE_VIEWER | Read only |

Write calls are registering a vehicle, ingesting a ping, and creating a geofence. A viewer who tries those receives HTTP 403.

## curl

Register a vehicle:

```bash
curl -u dispatcher:dispatcher-secret -H "Content-Type: application/json" ^
  -d "{\"vehicleCode\":\"VAN-1\",\"displayName\":\"Van 1\",\"driverName\":\"Ada\"}" ^
  http://localhost:8091/api/v1/vehicles
```

Ingest a ping:

```bash
curl -u dispatcher:dispatcher-secret -H "Content-Type: application/json" ^
  -d "{\"latitude\":40.0,\"longitude\":-73.0,\"speedKph\":42.5,\"headingDegrees\":180}" ^
  http://localhost:8091/api/v1/vehicles/VAN-1/pings
```

Nearest vehicles:

```bash
curl -u viewer:viewer-secret ^
  "http://localhost:8091/api/v1/vehicles/nearest?latitude=40.01&longitude=-73.0&limit=5"
```

Create a geofence and list alerts:

```bash
curl -u dispatcher:dispatcher-secret -H "Content-Type: application/json" ^
  -d "{\"fenceName\":\"depot\",\"latitude\":40.0,\"longitude\":-73.0,\"radiusMeters\":500}" ^
  http://localhost:8091/api/v1/geofences

curl -u viewer:viewer-secret http://localhost:8091/api/v1/alerts
```

Drop the `^` line continuations when the shell is bash, and use `\` instead.

## WebSocket

The STOMP endpoint is `/ws`. The broker destination prefix is `/topic`. After each ping, FleetPulse sends the broadcast to `/topic/fleet`.

## Tests

```powershell
.\mvnw.cmd test
```

Unit tests check the haversine distance (about 111 km per degree of latitude) and the fence rule: inside then outside raises one alert, and a second outside ping does not. The Spring Boot test starts a MongoDB 7 Testcontainers container, registers two vehicles, checks that nearest search returns the closer one first, checks that a ping outside a fence shows up in alerts, and checks that a viewer cannot post a ping.

## Map UI

The React app in `frontend` proxies `/api` and the STOMP socket `/ws` to port 8091. Start MongoDB and the API, then:

```powershell
cd frontend
npm run dev
```

Open `http://localhost:5173`. `dispatcher` can register vehicles, send pings, and draw a fence. `viewer` can watch the map, search nearest vehicles, and read alerts.

## Out of scope

FleetPulse does not bill trips and does not compute road routes. Distance is straight-line haversine only.
