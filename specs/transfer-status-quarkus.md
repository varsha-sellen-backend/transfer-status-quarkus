# transfer-status-quarkus

## Purpose
A Quarkus service that reads transfer events from Kafka, keeps a read model of
each transfer's status in PostgreSQL, and serves it over a REST API. It is a
migration exercise: the kind of service I would normally build in Spring Boot,
built in Quarkus instead, with notes on how the concepts map.

## Acceptance criteria
1. Consume TransferCreated, TransferCompleted and TransferFailed events from the
   topic `transfers.events` using SmallRye Reactive Messaging. Invalid events are
   sent to a dead letter topic together with the rejection reason.
2. Store a `transfer_status` table (id, status, amount, currency, version,
   updated_at) using Hibernate ORM with Panache, with the schema managed by Flyway.
3. Processing is idempotent: a duplicate event, or an older version that arrives
   late, leaves the stored state unchanged.
4. `GET /transfers/{id}` returns the transfer's status. An unknown id returns a
   404 problem response.
5. `GET /transfers?status&limit` lists transfers with a capped limit and a stable
   order.
6. Every error response is RFC 7807 `application/problem+json`.
7. SmallRye Health checks, plus Micrometer metrics for events processed,
   rejected and duplicated.
8. Tests come before code and use Quarkus tests with Dev Services for Kafka and
   PostgreSQL.
9. Runs in JVM mode in Docker. A native build is optional and appears in the
   README only if I measured it myself.
10. The README has migration notes: a table of Spring Boot concepts and their
    Quarkus equivalents, and what surprised me.

## Out of scope
Authentication, any UI, and producing events in production code (a small test
producer is enough).
