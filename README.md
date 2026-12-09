# transfer-status-quarkus

A Quarkus service that reads transfer events from Kafka, keeps a read model of
each transfer's status in PostgreSQL, and serves it over a REST API.

I built it as a migration exercise. It's the kind of service I would normally
write in Spring Boot, written in Quarkus instead, with notes on how the
concepts map. The spec is in [`specs/transfer-status-quarkus.md`](specs/transfer-status-quarkus.md)
and the build plan is in [`PLAN.md`](PLAN.md). Each acceptance criterion was
built test first: one commit with the failing test, then one with the code
that makes it pass. Run `git log --reverse` to see the order.

**Stack:** Java 21, Quarkus 3.40 (LTS), Maven, Quarkus REST, SmallRye Reactive
Messaging (Kafka), Hibernate ORM with Panache, Flyway, PostgreSQL, SmallRye
Health, Micrometer (Prometheus).

## Running it

You need Java 21 and Docker. Docker is needed for the tests too, because Quarkus
Dev Services starts PostgreSQL and Kafka containers for them.

```bash
./mvnw test                         # all tests, with Dev Services
./mvnw quarkus:dev                  # dev mode with live reload; Dev UI at http://localhost:8080/q/dev-ui
./mvnw package -DskipTests && docker compose up --build   # JVM mode in Docker, with PostgreSQL and Kafka
scripts/docker-smoke-test.sh        # builds, starts everything, sends one event, checks the API
```

In Docker the service is configured only through environment variables:
`QUARKUS_DATASOURCE_JDBC_URL`, `QUARKUS_DATASOURCE_USERNAME`,
`QUARKUS_DATASOURCE_PASSWORD` and `KAFKA_BOOTSTRAP_SERVERS`.

## API

| Request | Result |
|---|---|
| `GET /transfers/{id}` | 200 with `{id, status, amount, currency, version, updatedAt}`, or a 404 problem |
| `GET /transfers?status=COMPLETED&limit=20` | 200 with a JSON array, newest `updatedAt` first, then `id`. `status` is optional. `limit` defaults to 20, max 100 |
| `GET /q/health/live`, `/q/health/ready` | SmallRye Health. Readiness covers the database and the Kafka channel |
| `GET /q/metrics` | Prometheus format, including `transfer_events_total{outcome="processed\|duplicate\|rejected"}` |

Every error is `application/problem+json` (RFC 7807), for example:

```json
{"type":"urn:problem-type:transfer-not-found","title":"Transfer not found","status":404,
 "detail":"No transfer with id 'abc'","instance":"/transfers/abc"}
```

Errors Quarkus raises itself (unknown path, wrong method) use
`"type":"about:blank"`. A 500 response never includes the exception message.

## Events

Topic `transfers.events`, keyed by transfer id, JSON values:

```json
{"type":"TransferCompleted","transferId":"t-1","version":2,"amount":10.00,"currency":"EUR",
 "occurredAt":"2026-12-01T09:00:05Z"}
```

`type` is `TransferCreated`, `TransferCompleted` or `TransferFailed`.
`TransferFailed` may also carry a `reason`, which is accepted but not stored.

- **Highest version wins.** The write is a single
  `INSERT ... ON CONFLICT DO UPDATE ... WHERE stored.version < event.version`.
  The check and the write are one atomic statement, so a duplicate or a late,
  older event changes nothing. That holds even if two consumers process the
  same id at once.
- An event for an unknown id creates the row, so a `TransferCompleted` that
  arrives before its `TransferCreated` still produces the right final state.
- `updated_at` is the event's `occurredAt`, not the processing time.
- **Invalid events** go to `transfers.events.dlq` with the reason in the
  `dead-letter-reason` header. Invalid means malformed JSON, an unknown type,
  a missing field, version below 1, amount at or below 0, or a currency that
  is not ISO 4217.

**Known limitation:** any exception sends the message to the dead letter
topic, including a temporary database outage. A production version would
retry transient errors before giving up.

## Performance

I have not measured startup time, memory use, or a native build. So this
README makes no claims about them. If I measure them, I will add the numbers
here with the machine and the command I used.

## Migration notes: Spring Boot → Quarkus

| Spring Boot | Quarkus (as used here) | Note |
|---|---|---|
| `spring-boot-starter-*` | Quarkus extensions (`quarkus-rest`, `quarkus-messaging-kafka`, ...) | Extensions also do work at build time, not only at runtime |
| `@SpringBootApplication` + `main` | Nothing needed | Quarkus generates the main class |
| Component scanning, `@Component` / `@Service` | CDI: `@ApplicationScoped`, `@Singleton` | Beans are found and wired at build time (ArC). Wiring errors fail the build |
| `@Autowired` | `@Inject` (field or constructor) | |
| `@Configuration` + `@Bean` | `@Produces` methods | |
| `application.yml`, `@Value`, `@ConfigurationProperties` | `application.properties`, `@ConfigProperty`, `@ConfigMapping` | Profiles are prefixes: `%dev.`, `%test.`, `%prod.` |
| `@RestController`, `@GetMapping`, `@PathVariable` | Jakarta REST: `@Path`, `@GET`, `@PathParam` | |
| `@ControllerAdvice` + `@ExceptionHandler` | `@ServerExceptionMapper` | Spring 6 has `ProblemDetail` built in. Quarkus core does not, so `Problem` is a small record |
| Spring Data JPA repository interface | Panache active record (`TransferStatus.findById`) or `PanacheRepository` | Queries are written with field names: `find("status", sort, value)` |
| `@Transactional` (Spring) | `@Transactional` (`jakarta.transaction`) | Same idea, different annotation |
| Flyway auto-config | `quarkus-flyway` + `quarkus.flyway.migrate-at-start=true` | Not on by default |
| `spring.jpa.hibernate.ddl-auto=validate` | `quarkus.hibernate-orm.schema-management.strategy=validate` | |
| `@KafkaListener` | `@Incoming("channel")` + `mp.messaging.incoming.<channel>.*` config | The code names a channel, and config binds it to a topic |
| `DefaultErrorHandler` + `DeadLetterPublishingRecoverer` | `failure-strategy=dead-letter-queue` | Configuration only, no code |
| Listener thread pool | `@Blocking` to leave the event loop | Blocking calls on the event loop are an error |
| Actuator health | SmallRye Health (`/q/health/live`, `/q/health/ready`) | Extensions register their own checks |
| Actuator + Micrometer | `quarkus-micrometer-registry-prometheus` (`/q/metrics`) | Same `MeterRegistry` API |
| `@SpringBootTest` + Testcontainers | `@QuarkusTest` + Dev Services | No container code at all, as long as no URL is configured |
| Spring Boot DevTools | `quarkus:dev` live reload + Dev UI | |
| Executable fat jar | Fast-jar in `target/quarkus-app/` | Run `quarkus-run.jar`. The Dockerfile copies its four layers separately |

### What surprised me

_To be written by me after working through the code. Candidate points the
build turned up, to confirm or replace in my own words:_

- Some tests passed before I wrote any code: the default 404 for unknown
  paths, and the health checks that extensions add on their own.
- Jakarta REST answers **404**, not 400, when it cannot convert a query
  parameter. So `limit` and `status` are read as strings and validated by hand.
- Dev Services needs no test configuration at all, but it does need a working
  Docker. Its Kafka provider and image can be changed with configuration.
