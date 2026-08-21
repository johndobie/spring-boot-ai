---
name: spring-boot-conventions
description: Minimal Spring Boot conventions distilled from real builds — what actually matters, nothing speculative.
location: project
---

# Spring Boot: What Actually Matters
A short list - just the basics.

When this skill is used to build a project, copy this file into that project at `.claude/skills/spring-boot-conventions/SKILL.md` (`location: project`) as part of the initial build, so the conventions travel with the repo.

## Structure & Dependency Injection

- Java 25, Gradle, with dependency versions in a `libs.versions.toml` version catalog rather than scattered in `build.gradle.kts`. Include Lombok.
- Inject dependencies through the constructor. Use `@RequiredArgsConstructor` on `private final` fields. No `@Autowired` fields, no setters.
- Use the right annotation for the job: `@Service`, `@Repository`, `@RestController`, `@Configuration`. Don't just use `@Component` for everything.
- Organize packages by role: `controller`, `service`, `repository`, `model`, `dto`, `exception`, `config`, under `com.johndobie.<app>`.
- Services should be stateless. Don't store per-request data in a service's fields.

## Web Layer & Error Handling

- Controllers should return DTOs, not database entities. A record is fine for a response type.
- Give each controller a named constant for its base path. Reuse it in the mapping and in tests, instead of typing the path string everywhere.
- Validate input where it enters the app — annotations on the parameter for simple query params, `@Valid` on the request body for anything bigger.
- Handle errors in one place with `@RestControllerAdvice`. Map the specific exceptions you expect, and add a catch-all for anything else. Log the real error, but return a plain, safe message to the caller.
- Pick the status code that matches the problem: bad input from the caller is `400`, an unexpected failure is `500`. Don't return `200` for something that didn't work.

## Configuration

- Keep config out of the code. Put it in `application.yml`, and let environment variables override the defaults, e.g. `${DB_HOST:localhost}`.
- Only add a new Spring profile if it actually behaves differently. A `dev`/`prod` split with no real differences is not worth it.
- Default the datasource to Postgres. Add a `test` profile (`application-test.yml`) that swaps in an in-memory H2 database, so tests and `./gradlew bootRun` don't need Docker or a real database running.
- Declare H2 as `runtimeOnly`, not `testImplementation`. If it's test-scoped, `./gradlew bootRun` with the `test` profile can't find the driver and fails to start — only the test task can see it.
- Turn off `open-in-view` (`spring.jpa.open-in-view: false`). It's on by default, and it lets the web layer trigger lazy database loads without you noticing. Off means those queries fail loudly in the service layer instead, where they belong.

## Docker & CI

- Build the app as a Docker image with a multi-stage Dockerfile: one stage to build the jar, a slim stage to run it. Keeps the shipped image small.
- Use Docker Compose to bring up the app with what it actually needs: Postgres for the real database, Prometheus to scrape its metrics, and Grafana with a pre-provisioned dashboard to view them. One `docker compose up` should get someone a working local stack with no extra setup.
- Set the Dockerfile and Compose stack up as part of the initial build, not something bolted on once the app already works. If it doesn't run in Docker from day one, it'll drift from what actually ships.
- Add a GitHub Actions workflow by default: build and run the full test suite on every push/PR, and build the Docker image to catch anything that only breaks in the container. Every service gets this, not just the ones that end up mattering.

## Logging & Observability

- Log with SLF4J (`@Slf4j`), not `System.out`. Use placeholders like `log.warn("x failed for {}", id, ex)` instead of building strings by hand.
- Only turn on the actuator endpoints you actually use — usually `health` and `info`. Add `metrics` and `prometheus` once something is scraping them.
- Add the git-commit plugin so `/actuator/info` shows which build is running.
- Track anything worth alerting on as a named metric via `MeterRegistry`. Tag it (e.g. with a `reason`) so you can tell which case happened without reading logs.

## Testing

- **Unit test** (JUnit 5 + Mockito) — tests the logic on its own. If a real lightweight object (like `SimpleMeterRegistry`) is easy to use, use it instead of a mock.
- **Slice test** (`@WebMvcTest`) — tests the web layer: requests, validation, routing. Mock the service.
- On Spring Boot 4.1+, `@WebMvcTest` moved into its own `spring-boot-webmvc-test` module and package. Depend on that module directly (not just `spring-boot-starter-test`), and import it from `org.springframework.boot.webmvc.test.autoconfigure`, not the old `org.springframework.boot.test.autoconfigure.web.servlet` — the old import fails to compile with no hint about where it went.
- **Integration test** (`@SpringBootTest`, random port, `TestRestTemplate`) — tests everything wired together, using the in-memory profile.
- **Actuator test** — just checks `/actuator/health` and `/actuator/info` respond. Cheap, and catches a broken ops endpoint early.
- Name tests after the behavior they check, e.g. `shouldDoXwhenY`.

## Documentation

- Every service gets a README: what it does, its architecture, the API, config, how to run it locally, how to test it, and common troubleshooting.
- The architecture diagram must show the Docker setup explicitly — the services running in Docker Compose (the app, the database, anything scraping/viewing metrics), drawn as their own boundary, not just the in-process request flow. This is required, not optional: a diagram that only shows controller → service → repository and leaves out how the thing actually runs is incomplete.
- Any architecture or flow diagram goes in an editable format (`.drawio`, `.excalidraw`) plus a rendered `.svg` embedded in the README, so someone can actually open and change it later, not just look at a picture.
- Diagrams need to be high quality, not a rough sketch. Concretely: a dark canvas with a monospace design system (not default white boxes), curved connectors color-coded by what kind of flow they represent (HTTP, persistence, metrics, dashboard queries, CI — each a distinct color), a legend naming those colors, port/pin annotations on services (`:8080`, `/actuator/health`), real method or metric names in the boxes rather than generic labels, and a one- or two-line caption under the diagram stating its claim in prose. "Clear boxes with labels" alone is not the bar — it undershoots badly if that's all you aim for.
- Write or update the README and diagrams last, in the same piece of work — once the code, tests, Docker, and CI actually work — so they describe what was actually built, not what was planned.
