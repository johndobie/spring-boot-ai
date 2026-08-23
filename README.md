# spring-boot-ai

This code was generated to accompany this blog
https://johndobie.com/blog/better-spring-boot-with-ai/

A minimal Spring Boot service that echoes back a message and persists it to Postgres — observable through Prometheus and a ready-made Grafana dashboard. Built as a reference example of a well-instrumented, containerized Spring Boot service, following the [`spring-boot-conventions`](.claude/skills/spring-boot-conventions/SKILL.md) skill.

## Contents

- [Architecture](#architecture)
- [Requirements](#requirements)
- [Project layout](#project-layout)
- [API](#api)
- [Configuration](#configuration)
- [Running locally](#running-locally)
  - [Full stack with Docker Compose](#full-stack-with-docker-compose-recommended)
  - [App only, against Docker Postgres](#app-only-against-docker-postgres)
  - [App only, against H2](#app-only-against-h2-no-docker)
- [Testing](#testing)
- [Observability](#observability)
  - [Fire a message and see it in Prometheus](#fire-a-message-and-see-it-in-prometheus)
  - [Grafana dashboard](#grafana-dashboard)
- [CI/CD](#cicd)
- [Troubleshooting](#troubleshooting)

## Architecture

![spring-boot-ai system architecture: a request flows from the developer through EchoController, EchoService, and EchoMessageRepository into Postgres; Prometheus scrapes the app's metrics endpoint every 5 seconds and Grafana queries Prometheus for the dashboard the developer views in a browser; all four services run together under Docker Compose, while GitHub Actions independently builds and verifies the Docker image on every push.](docs/svg/architecture.svg)

Editable versions of the same diagram: [`.drawio`](docs/drawio/architecture.drawio) · [`.excalidraw`](docs/excalidraw/architecture.excalidraw) — every box, label, and connector is an individual, movable shape in each.

## Requirements

| Tool | Version | Needed for |
|---|---|---|
| Java (JDK) | 25 | Building/running the app directly |
| Docker & Docker Compose | recent | Running the full local stack |

The Gradle wrapper (`./gradlew`) is checked in, so no local Gradle install is required.

## Project layout

```
src/main/java/com/johndobie/springbootai/
├── SpringBootAiApplication.java    Spring Boot entry point
├── controller/EchoController.java  GET /v1/echo
├── service/EchoService.java        Business logic + metrics
├── repository/EchoMessageRepository.java  Spring Data JPA repository
├── model/EchoMessage.java          JPA entity persisted to Postgres
├── dto/EchoResponse.java           API response record
└── exception/                      Centralized error handling (@RestControllerAdvice)

src/main/resources/
├── application.yml       Default config (Postgres datasource, actuator, logging)
└── application-test.yml  `test` profile — in-memory H2 datasource

src/test/java/com/johndobie/springbootai/
├── SpringBootAiApplicationTests.java  Context-loads smoke test
├── EchoIntegrationTest.java           Full HTTP → service → H2 integration test
├── ActuatorEndpointsTest.java         Health/info endpoint checks
├── controller/EchoControllerTest.java Web-layer slice test
└── service/EchoServiceTest.java       Unit tests (Mockito + SimpleMeterRegistry)

docker/
├── prometheus/prometheus.yml       Scrape config (targets spring-boot-ai:8080)
└── grafana/
    ├── provisioning/datasources/   Auto-registers the Prometheus datasource
    ├── provisioning/dashboards/    Auto-loads dashboards from ./dashboards
    └── dashboards/spring-boot-ai.json  Pre-built "Spring Boot AI" dashboard

Dockerfile          Multi-stage build (JDK build stage → slim JRE runtime)
docker-compose.yml   postgres + spring-boot-ai + prometheus + grafana
.github/workflows/ci.yml  Build/test + Docker image verification
.claude/skills/spring-boot-conventions/  The conventions this service was built to
```

## API

### `GET /v1/echo`

Echoes back the given message and persists it as an `EchoMessage` row.

**Query parameters**

| Name | Type | Required | Notes |
|---|---|---|---|
| `message` | string | yes | Must not be blank |

**Example**

```bash
curl "http://localhost:8080/v1/echo?message=hello"
```

```json
{
  "message": "hello",
  "timestamp": "2026-08-21T08:27:56.842834799Z"
}
```

A blank or missing `message` returns `400 Bad Request` with a structured error body (see `GlobalExceptionHandler`) and nothing is persisted.

### Actuator endpoints

| Endpoint | Purpose |
|---|---|
| `GET /actuator/health` | Liveness/readiness |
| `GET /actuator/info` | Build/git metadata |
| `GET /actuator/metrics` | Browse individual Micrometer metrics |
| `GET /actuator/prometheus` | Prometheus text-format scrape endpoint |

## Configuration

All configuration is externalized via `application.yml` and environment variables — nothing is hardcoded. Defaults match the values used in `docker-compose.yml`, so the compose stack works out of the box.

| Env var | Default | Description |
|---|---|---|
| `DB_HOST` | `localhost` | Postgres host |
| `DB_PORT` | `5432` | Postgres port |
| `DB_NAME` | `springbootai` | Postgres database name |
| `DB_USERNAME` | `springbootai` | Postgres user |
| `DB_PASSWORD` | `springbootai` | Postgres password |

The `test` Spring profile (`application-test.yml`) overrides the datasource to use an **in-memory H2 database** instead of Postgres — see [Testing](#testing).

## Running locally

### Full stack with Docker Compose (recommended)

Brings up Postgres, the app, Prometheus, and Grafana together:

```bash
docker compose up --build
```

| Service | URL | Credentials |
|---|---|---|
| spring-boot-ai API | http://localhost:8080 | — |
| Postgres | localhost:5432 | `springbootai` / `springbootai`, db `springbootai` |
| Prometheus | http://localhost:9090 | — |
| Grafana | http://localhost:3000 | `admin` / `admin` (anonymous viewer access is also enabled) |

Data persists across restarts in named Docker volumes (`springbootai-postgres-data`, `springbootai-prometheus-data`, `springbootai-grafana-data`). To wipe everything, including data:

```bash
docker compose down -v
```

### App only, against Docker Postgres

If you only want Postgres in Docker and want to run/debug the app from your IDE or `./gradlew bootRun`:

```bash
docker compose up -d postgres
./gradlew bootRun
```

The default `application.yml` values (`DB_HOST=localhost`, etc.) already point at the Postgres container's published port.

### App only, against H2 (no Docker)

For a completely dependency-free run, activate the `test` profile, which swaps in an in-memory H2 database:

```bash
SPRING_PROFILES_ACTIVE=test ./gradlew bootRun
```

## Testing

```bash
./gradlew test
```

- **Unit tests** (`EchoServiceTest`) mock the repository and use a real `SimpleMeterRegistry` to assert the `echo.messages` counter increments — no Spring context.
- **Web-layer slice test** (`EchoControllerTest`) uses `@WebMvcTest` with a mocked `EchoService`.
- **Integration test** (`EchoIntegrationTest`) boots the full Spring context on a random port with the `test` profile active (in-memory H2), fires real HTTP requests via `TestRestTemplate`, and asserts rows land in the repository — including that a validation failure persists nothing.
- **Actuator test** (`ActuatorEndpointsTest`) checks `/actuator/health` and `/actuator/info`.

`./gradlew build` runs the full test suite as part of building the jar.

## Observability

The app publishes:

- The standard Spring Boot **`http_server_requests_seconds`** timer (auto-instrumented for every endpoint, tagged by `uri`, `method`, `status`, `outcome`) with histogram buckets enabled so Prometheus can compute percentiles.
- A custom **`echo_messages_total`** counter, incremented once per call to `EchoService.echo(...)`.

Both are exposed at `/actuator/prometheus` in Prometheus text format and scraped by the `prometheus` service every 5 seconds (`docker/prometheus/prometheus.yml`).

### Fire a message and see it in Prometheus

1. Start the stack:

   ```bash
   docker compose up -d --build
   ```

2. Fire a few echo requests:

   ```bash
   curl "http://localhost:8080/v1/echo?message=hello-metrics"
   curl "http://localhost:8080/v1/echo?message=another-one"
   ```

3. Confirm the app itself is reporting the counter:

   ```bash
   curl -s http://localhost:8080/actuator/prometheus | grep echo_messages_total
   # echo_messages_total{application="spring-boot-ai"} 2.0
   ```

4. Give Prometheus a few seconds to scrape (default interval is 5s), then query it directly:

   ```bash
   curl -s 'http://localhost:9090/api/v1/query?query=echo_messages_total' | jq
   ```

   Or open the Prometheus UI at **http://localhost:9090/graph** and run:

   ```promql
   echo_messages_total
   ```

   Useful follow-up queries:

   ```promql
   # Request rate to the echo endpoint
   sum(rate(http_server_requests_seconds_count{uri="/v1/echo"}[1m]))

   # p95 latency of the echo endpoint
   histogram_quantile(0.95, sum(rate(http_server_requests_seconds_bucket{uri="/v1/echo"}[5m])) by (le))
   ```

### Grafana dashboard

Open **http://localhost:3000** (login `admin` / `admin`, or just continue anonymously) and go to the pre-provisioned **"Spring Boot AI"** dashboard (`/d/spring-boot-ai/spring-boot-ai`). It ships with:

- **Total Echo Messages** — current value of `echo_messages_total`
- **Echo Request Rate (req/s)** — rate of calls to `/v1/echo`
- **Echo p95 Latency** — p95 latency for `/v1/echo`
- **Echo Requests by Status** — request rate broken down by HTTP status code

The Prometheus datasource and the dashboard are both auto-provisioned on Grafana startup (`docker/grafana/provisioning/`) — no manual setup needed.

## CI/CD

`.github/workflows/ci.yml` runs on every push to `main` and every pull request:

1. **`build-and-test`** — sets up JDK 25, runs `./gradlew build` (compiles, runs the full test suite, builds the jar), and uploads the test report as an artifact if anything fails.
2. **`docker-build`** — builds the Docker image (build-only, not pushed anywhere) to catch Dockerfile regressions.

## Troubleshooting

- **App container fails to start / can't reach Postgres**: the `spring-boot-ai` service waits on Postgres's healthcheck (`depends_on: condition: service_healthy`), so this usually means Postgres itself failed to start — check `docker compose logs postgres`.
- **`docker compose build` hangs pulling base images**: usually a transient registry timeout; re-run `docker compose build`.
- **Grafana panels show "No data"**: give Prometheus a few scrape cycles (5s interval) after the app starts, and make sure you've actually called `/v1/echo` at least once — `echo_messages_total` and the `http_server_requests_seconds` series for `/v1/echo` only exist after the first request.
- **Integration tests fail locally**: they run against in-memory H2 via the `test` profile and don't need Docker or Postgres running — if they fail, it's a real regression, not an environment issue.
