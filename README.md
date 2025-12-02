# Energy Management System (EMS)

Distributed microservice platform for managing users and IoT energy devices. Now extended with asynchronous messaging, monitoring, and historical energy charts.

## Architecture

- **Traefik v3** reverse proxy: routes `/auth`, `/users`, `/devices`, `/api/monitoring`, `/` (frontend); handles CORS and JWT forward auth.
- **Microservices (Spring Boot 3 / Java 17)**
  - `auth-service`: credentials, JWT issuance/validation.
  - `user-service`: user profiles; publishes `USER_CREATED` sync events.
  - `device-service`: device CRUD/assignment; publishes `DEVICE_CREATED` sync events; consumes `USER_CREATED`.
  - `monitoring-service`: consumes sync events and device measurements, aggregates hourly kWh, exposes monitoring API.
- **Databases (PostgreSQL 15)**: `auth_db`, `user_db`, `device_db`, `monitoring_db`.
- **Message broker (RabbitMQ 3-management)**
  - Queue `sync.events`: user/device synchronization events.
  - Queue `device.measurements`: device telemetry.
- **Device simulator**: standalone Java console app producing synthetic measurements to RabbitMQ.
- **Frontend**: React SPA (Traefik-served) with dashboard and new energy history view.

The deployment diagram is available at `docs/deployment.puml` (PlantUML) and `docs/deployment_diagram.pdf`.

## Services & Ports (via Traefik)

- Frontend SPA: `http://localhost/`
- Auth API: `http://localhost/auth`
- User API: `http://localhost/users`
- Device API: `http://localhost/devices`
- Monitoring API: `http://localhost/api/monitoring`
- Traefik dashboard: `http://localhost:8080`
- RabbitMQ management UI: `http://localhost:15672` (user/pass: `ems`/`ems`)

## Running with Docker

```bash
# from repository root
docker compose up --build
```

Containers started: Traefik, RabbitMQ, 4 Postgres DBs, auth-service, user-service, device-service, monitoring-service, frontend.

## Building services locally

Each Spring Boot service can be built with Maven:

```bash
cd auth-service && mvn -DskipTests package
cd user-service && mvn -DskipTests package
cd device-service && mvn -DskipTests package
cd monitoring-service && mvn -DskipTests package
```

Frontend build (inside `frontend`):

```bash
npm install
npm run build
```

## Device Data Simulator

- Location: `device-simulator/`
- Config: `src/main/resources/simulator.properties` or env vars
  - `SIM_DEVICE_ID`, `SIM_RABBIT_HOST`, `SIM_RABBIT_PORT`, `SIM_RABBIT_USER`, `SIM_RABBIT_PASSWORD`, `SIM_QUEUE`, `SIM_INTERVAL_SECONDS`
- Build & run:

```bash
cd device-simulator
mvn -DskipTests package
java -jar target/device-simulator-0.0.1-SNAPSHOT-shaded.jar
```

The simulator publishes JSON measurements to `device.measurements` (e.g., every 5s) with fields: `timestamp`, `deviceId`, `measurementValue`.

## Monitoring API (new)

- `GET /api/monitoring/my/day?date=YYYY-MM-DD` — aggregates hourly kWh for the authenticated user’s devices (Authorization header required).
- `GET /api/monitoring/devices/{deviceId}/day?date=YYYY-MM-DD` — hourly kWh for a specific device.

## Frontend (new energy history)

- Route `/energy-history`: select a date, view hourly bar chart (0–23h) and total daily kWh for the logged-in user.
- Access via dashboard button “View energy history” on the landing page.

## Event & data flows

- User creation → `user-service` publishes `USER_CREATED` to `sync.events`; consumed by `device-service` and `monitoring-service` for local user mirrors.
- Device creation → `device-service` publishes `DEVICE_CREATED` to `sync.events`; consumed by `monitoring-service` to upsert devices.
- Measurements → `device.measurements` consumed by `monitoring-service`, aggregated into `hourly_consumption` per device/hour.
- Monitoring queries → monitoring-service calls `device-service` (`/devices/owner/{ownerId}`) using caller’s JWT to fetch current device ownership before aggregating hourly values.

## Example end-to-end flow

1. Start stack: `docker compose up --build`.
2. Register/login via frontend, create/assign a device.
3. Configure simulator `SIM_DEVICE_ID` with that device UUID, run simulator to stream measurements.
4. Open `/energy-history`, pick today’s date, observe hourly consumption bars; verify RabbitMQ UI for message flow if needed.

## Notes

- JWT middleware remains unchanged (Traefik forward auth to `auth-service`).
- DB schemas evolve via JPA `ddl-auto=update`; no existing endpoints were removed or altered.
