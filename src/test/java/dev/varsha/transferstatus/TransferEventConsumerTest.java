package dev.varsha.transferstatus;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;

import jakarta.inject.Inject;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import io.quarkus.test.junit.QuarkusTest;

/** Criterion 1: consume transfer events; invalid events go to the dead letter topic with a reason. */
@QuarkusTest
class TransferEventConsumerTest {

    static final Duration TIMEOUT = Duration.ofSeconds(20);

    @Inject
    TestKafka kafka;

    @Test
    void transferCreatedStoresStatusCreated() {
        String id = TestTransfers.newId();
        kafka.send(id, TestKafka.event("TransferCreated", id, 1, "250.00", "EUR", "2026-12-01T09:00:00Z"));

        awaitStatus(id, "CREATED");
        given().when().get("/transfers/{id}", id)
                .then()
                .body("amount", equalTo(250.0f))
                .body("currency", equalTo("EUR"))
                .body("version", equalTo(1))
                .body("updatedAt", equalTo("2026-12-01T09:00:00Z"));
    }

    @Test
    void transferCompletedMovesStatusToCompleted() {
        String id = TestTransfers.newId();
        kafka.send(id, TestKafka.event("TransferCreated", id, 1, "10.00", "EUR", "2026-12-01T09:00:00Z"));
        kafka.send(id, TestKafka.event("TransferCompleted", id, 2, "10.00", "EUR", "2026-12-01T09:00:05Z"));

        awaitStatus(id, "COMPLETED");
    }

    @Test
    void transferFailedMovesStatusToFailed() {
        String id = TestTransfers.newId();
        kafka.send(id, TestKafka.event("TransferCreated", id, 1, "10.00", "EUR", "2026-12-01T09:00:00Z"));
        kafka.send(id, """
                {"type":"TransferFailed","transferId":"%s","version":2,"amount":10.00,"currency":"EUR",
                 "occurredAt":"2026-12-01T09:00:05Z","reason":"insufficient funds"}""".formatted(id));

        awaitStatus(id, "FAILED");
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
            malformed JSON     | not json at all                                                                                                   | malformed event
            unknown type       | {"type":"TransferPending","transferId":"x1","version":1,"amount":1,"currency":"EUR","occurredAt":"2026-12-01T09:00:00Z"} | malformed event
            missing id         | {"type":"TransferCreated","version":1,"amount":1,"currency":"EUR","occurredAt":"2026-12-01T09:00:00Z"}                   | transferId must not be blank
            version 0          | {"type":"TransferCreated","transferId":"x2","version":0,"amount":1,"currency":"EUR","occurredAt":"2026-12-01T09:00:00Z"} | version must be greater than 0
            negative amount    | {"type":"TransferCreated","transferId":"x3","version":1,"amount":-5,"currency":"EUR","occurredAt":"2026-12-01T09:00:00Z"} | amount must be greater than 0
            unknown currency   | {"type":"TransferCreated","transferId":"x4","version":1,"amount":1,"currency":"EUX","occurredAt":"2026-12-01T09:00:00Z"} | currency must be an ISO 4217 code
            missing occurredAt | {"type":"TransferCreated","transferId":"x5","version":1,"amount":1,"currency":"EUR"}                                     | occurredAt must not be null
            """)
    void invalidEventGoesToDeadLetterTopicWithReason(String name, String payload, String expectedReason) {
        String key = "dlq-" + TestTransfers.newId();
        kafka.send(key, payload);

        ConsumerRecord<String, String> deadLetter = kafka.awaitDeadLetter(key, TIMEOUT);

        assertEquals(payload, deadLetter.value());
        String reason = TestKafka.header(deadLetter, "dead-letter-reason");
        assertNotNull(reason, "dead-letter-reason header");
        assertTrue(reason.contains(expectedReason), "reason was: " + reason);
    }

    static void awaitStatus(String id, String status) {
        TestTransfers.awaitTrue(TIMEOUT, () -> {
            var response = given().when().get("/transfers/{id}", id);
            return response.statusCode() == 200 && status.equals(response.jsonPath().getString("status"));
        }, "transfer " + id + " to reach " + status);
    }
}
