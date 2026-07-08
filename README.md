# Car Service Manager

A small web application for a car service shop: staff can register cars, assign services to them,
move a service through its lifecycle, and filter services by car and/or status. Every create/update
is published as a domain event and persisted to an audit log.

**Stack:** Java 21 · Spring Boot 3.5 · Spring Data JPA · MySQL 8 (Flyway) · RabbitMQ · React + TypeScript · Docker Compose

---

## Run it

Everything comes up with a single command:

```bash
docker compose up --build
```

| Service | URL |
|---------|-----|
| Frontend | http://localhost:8081 |
| Backend API | http://localhost:8080/api |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Health | http://localhost:8080/actuator/health |
| RabbitMQ console | http://localhost:15672 (guest/guest) |

`depends_on` + healthchecks make the backend wait until MySQL and RabbitMQ are actually ready.
All config (DB credentials, ports, broker) is passed via environment variables — nothing is hardcoded.

To start from a completely clean database:

```bash
docker compose down -v   # -v also drops the MySQL volume
docker compose up --build
```

**Local development** (run the app from the IDE, infra in Docker):

```bash
docker compose -f local-docker-compose.yaml up   # MySQL + RabbitMQ only
./mvnw spring-boot:run
```

---

## Architecture & key decisions

This is intentionally a **single Spring Boot service, not a microservice split** — the domain is small,
so one well-structured module is simpler and easier to review than several services plus their wiring.

The one place I deliberately reached for a bigger pattern is the **event/audit flow**, implemented with a
**transactional outbox** to show a resilient, real-world approach rather than a naive publish:

```
create/update  ──►  domain row + outbox_event row  (same DB transaction)
                          │  (scheduled poller, every ~500ms)
                          ▼
                     RabbitMQ  ──►  audit consumer  ──►  audit_log
```

Because the business change and the outbox row commit together, an event is never lost for a committed
change and never published for a rolled-back one — even if RabbitMQ is down (the event waits and is sent
later). The consumer is idempotent (`processed_events` + unique `event_id`), so at-least-once redelivery
is safe.

**Resilience.** The publish step is guarded by Resilience4j `@Retry` (transient AMQP/IO errors, with
backoff) and a `@CircuitBreaker` that trips when the broker is unhealthy so the poller backs off instead
of hammering it — circuit breaking is applied **only** here, at the outbound broker dependency. The
poller re-attempts failed rows and parks them as `FAILED` after a few tries; the consumer side adds its
own listener retry and a dead-letter queue.

**Schema** is owned by **Flyway** (`db/migration/V1__init.sql`); Hibernate runs with `ddl-auto=none`, so
the database is versioned and reproducible rather than guessed from entities.

---

## Requirements coverage

### 1. CRUD endpoints
- `GET /api/cars` (paginated), `POST /api/cars`, `PUT /api/cars/{id}`
- `GET /api/services` (paginated, `?carId=&status=` — either / both / neither), `POST /api/services`, `PUT /api/services/{id}`
- Request/response **DTOs** everywhere — JPA entities are never exposed on the API.

### 2. License plate validation
- Custom `@ValidLicensePlate` enforcing the **Turkish plate format**: province code `01–81`, 1–3 letters,
  2–5 digits (e.g. `34 ABC 123`, `06A1234`). Case-insensitive on input; plates are normalized to uppercase.
- Uniqueness enforced by a DB unique index; a duplicate on `POST /api/cars` returns **409 Conflict** with a clear body.

### 3. Service status is a state machine
- Valid transitions `PENDING → IN_PROGRESS → DONE`, forward-only. Any skip/back/re-enter returns **400**
  with a message saying what was attempted and why.
- The rule lives in one place — `StatusTransitionPolicy` — so a new status is one line, not a rewrite.

### 4. Concurrency safety on updates
- Optimistic locking via a `@Version` field: a stale update loses cleanly with **409 Conflict** instead of
  silently overwriting a concurrent change.
- Proven by an integration test that loads a service, updates it from two "sessions", and asserts the
  second write is rejected.

### 5. Max 2 IN_PROGRESS per car (under concurrency)
A car may have at most **2** services `IN_PROGRESS` at once. When a service moves into `IN_PROGRESS`, the
service takes a **pessimistic row lock on the car** (`SELECT … FOR UPDATE`) and then counts active
services under that lock. Two concurrent requests for the same car are therefore serialized: the second
one only runs its count after the first has committed, sees 2, and is rejected — the count can never slip
to 3. The lock is per-car, so different cars are never blocked by each other.

### 6. Audit & event logging
- Every car/service create/update publishes a domain event (via the outbox above).
- The consumer persists each event to `audit_log` with **event type, entity type, entity id, timestamp,
  and JSON payload**, and writes a standardized `AUDIT …` application log line.
- Read it back over the API: `GET /api/audit?entityType=CAR|SERVICE&entityId=` (newest first).

---

## Frontend
React + TypeScript + Axios + Material UI, organized as two tabs (**Cars** and **Services**), UI localized in Turkish.

- **Cars tab** — a table of cars with create/edit dialogs. The create form surfaces the real backend
  message, including the 409 duplicate-plate case, as a proper error (not a generic one).
- **Services tab** — a table with filters by car, by status, and a **debounced title search** (350 ms,
  backed by the repository's title filter); a create-service dialog; status changes via a dropdown that
  only offers **valid next states** (from the API's `allowedNextStatuses`); and a separate edit dialog for
  title/description.
- A central **Axios response interceptor** maps every backend `ProblemDetail` into a typed `ApiError`, so
  a 409 on update (someone else changed the row) shows a clear message and reloads rather than failing
  silently.

---

## Testing
- **Unit tests** (Mockito + JUnit 5): service-layer logic — state machine, version check, max-2 guard,
  and that events are written on success but not on failure.
- **Integration tests** (Testcontainers: real MySQL + RabbitMQ): the optimistic-lock race, the max-2 rule
  under concurrent threads, and the end-to-end outbox → audit_log pipeline.

```bash
./mvnw test      # unit tests
./mvnw verify    # + integration tests (requires Docker)
```

---

## Observability & API docs
- **OpenAPI / Swagger UI** at `/swagger-ui.html`, generated from the controllers and DTOs.
- **Prometheus metrics** at `/actuator/prometheus`, including domain gauges `outbox_events_pending` and
  `outbox_events_failed` for backlog/DLQ visibility.
- **Correlation id** per request (`X-Correlation-Id`, generated if absent) stamped into every log line.
- **RFC 7807 ProblemDetail** errors with a machine-readable `code`; infrastructure/DB failures map to 503,
  anything unexpected to 500 (never a leaked stack trace).

---

## Assumptions & trade-offs
- **No authentication** — the brief scopes this to internal staff use; I assumed the app sits behind an
  internal network or an existing auth gateway.
- **Single scheduled outbox poller** — correct and simple for one instance; multiple replicas would need a
  `SELECT … FOR UPDATE SKIP LOCKED` claim (the idempotent consumer already makes double-publish harmless).
- **At-least-once delivery + idempotent consumer** over exactly-once — simpler and robust.
- **Max-2 uses a pessimistic car lock** rather than a DB constraint, since a unique index can't express
  "≤ 2 of a status" and counting without a lock has a race.
- **Turkish license-plate format** (province `01–81` + letters + digits) as a concrete, explicit choice;
  the brief allows a generic pattern, but a country-specific one is more realistic for the demo.
- **Staff-facing, low-concurrency workload.** The app targets a handful of shop staff, so request volume
  is modest and the design is synchronous (blocking JDBC/AMQP on virtual threads) — simple and correct
  here. The virtual-thread scaling capacity therefore stays largely latent; a customer-facing,
  high-throughput variant would justify a fuller async / event-driven design and would actually put that
  concurrency to work.
- **No caching.** The only naturally cacheable read is the rarely-changing car list, but at this traffic
  level a cache mostly adds invalidation complexity for negligible benefit. Under real load I'd cache the
  car list (Caffeine in-process, or Redis if shared across instances) and evict it on car create/update.

## With more time
- **Auth & roles** — Spring Security with role-based access (admin vs. staff/user), user account
  creation/login, and recording the acting user in `audit_log` (events currently capture *what* changed,
  not *who*).
- **Role-based work assignment** — with auth in place, assign each service to a specific mechanic (who
  handles what) and let admins assign/reassign jobs. Unassigned/shared jobs that anyone can pick up would
  still rely on the locking already in place, so two staff can't grab the same one.
- **Role-specific frontend screens** — an admin panel to manage staff (create employee accounts, see who
  is assigned to what) and browse the audit trail (the `GET /api/audit` endpoint already exists), plus a
  separate, restricted page for non-admin users.
- **Pricing & payments** — per-service pricing to compute the total service cost, plus a checkout flow
  with multiple payment options.
- **Observability stack** — Grafana + Prometheus dashboards and Loki for logs (keyed by the correlation
  id) on top of the metrics already exposed; distributed tracing (OpenTelemetry).
- **Hardening & ops** — request timing / rate limiting; scale the outbox relay into its own worker; an
  admin endpoint to inspect and replay events parked as failed.
- **Frontend & UI tests** — Selenium / Playwright end-to-end tests and richer pagination controls.
- **Microservices split** — with a broader scope, break the app into separate services (e.g. cars,
  services, audit) communicating over RabbitMQ, so the broker becomes a real inter-service integration
  backbone rather than an in-process audit channel. Each service would own its **own database with its
  own outbox table** (database-per-service), which is exactly how the transactional outbox scales in a
  distributed setup. Consumption would scale out horizontally — **competing consumers** on the same queue
  (concurrent listeners in RabbitMQ, or consumer groups in Kafka) — to process events in parallel for
  higher throughput.
