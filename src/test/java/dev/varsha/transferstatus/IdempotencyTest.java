package dev.varsha.transferstatus;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;

import dev.varsha.transferstatus.event.EventType;
import dev.varsha.transferstatus.event.TransferEvent;
import dev.varsha.transferstatus.service.TransferStatusService;
import io.quarkus.test.junit.QuarkusTest;

/** Criterion 3: duplicates and late, older versions do not change the stored state. */
@QuarkusTest
class IdempotencyTest {

    static final Instant T0 = Instant.parse("2026-12-01T09:00:00Z");

    @Inject
    TransferStatusService service;

    @Inject
    TestKafka kafka;

    @Test
    void olderVersionArrivingLateIsIgnored() {
        String id = TestTransfers.newId();
        service.apply(event(EventType.TransferCreated, id, 1, T0));
        service.apply(event(EventType.TransferCompleted, id, 2, T0.plusSeconds(5)));
        service.apply(event(EventType.TransferCreated, id, 1, T0));

        assertStored(id, "COMPLETED", 2, "2026-12-01T09:00:05Z");
    }

    @Test
    void duplicateEventIsIgnoredEvenIfItsTimestampDiffers() {
        String id = TestTransfers.newId();
        service.apply(event(EventType.TransferCreated, id, 1, T0));
        service.apply(event(EventType.TransferCreated, id, 1, T0.plusSeconds(60)));

        assertStored(id, "CREATED", 1, "2026-12-01T09:00:00Z");
    }

    @Test
    void laterEventArrivingFirstIsKeptWhenTheEarlierOneArrives() {
        String id = TestTransfers.newId();
        service.apply(event(EventType.TransferFailed, id, 2, T0.plusSeconds(5)));
        service.apply(event(EventType.TransferCreated, id, 1, T0));

        assertStored(id, "FAILED", 2, "2026-12-01T09:00:05Z");
    }

    /**
     * End to end through Kafka. The Dev Services topic has one partition, so the
     * marker event on another id is processed after the late event.
     */
    @Test
    void lateEventThroughKafkaDoesNotOverwrite() {
        String id = TestTransfers.newId();
        kafka.send(id, TestKafka.event("TransferCreated", id, 1, "10.00", "EUR", "2026-12-01T09:00:00Z"));
        kafka.send(id, TestKafka.event("TransferCompleted", id, 2, "10.00", "EUR", "2026-12-01T09:00:05Z"));
        kafka.send(id, TestKafka.event("TransferCreated", id, 1, "10.00", "EUR", "2026-12-01T09:00:00Z"));
        String marker = TestTransfers.newId();
        kafka.send(marker, TestKafka.event("TransferCreated", marker, 1, "1.00", "EUR", "2026-12-01T09:00:00Z"));

        TransferEventConsumerTest.awaitStatus(marker, "CREATED");
        assertStored(id, "COMPLETED", 2, "2026-12-01T09:00:05Z");
    }

    static TransferEvent event(EventType type, String id, long version, Instant occurredAt) {
        return new TransferEvent(type, id, version, new BigDecimal("10.00"), "EUR", occurredAt, null);
    }

    static void assertStored(String id, String status, int version, String updatedAt) {
        given().when().get("/transfers/{id}", id)
                .then()
                .statusCode(200)
                .body("status", equalTo(status))
                .body("version", equalTo(version))
                .body("updatedAt", equalTo(updatedAt));
    }
}
