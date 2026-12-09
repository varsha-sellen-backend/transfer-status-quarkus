package dev.varsha.transferstatus;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import java.time.Instant;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

/** Criterion 4: GET /transfers/{id}. */
@QuarkusTest
class TransferResourceGetTest {

    @Inject
    TestTransfers transfers;

    @Test
    void returnsStatusOfKnownTransfer() {
        String id = TestTransfers.newId();
        transfers.insert(id, "CREATED", "10.00", "EUR", 1, Instant.parse("2026-12-01T10:00:00Z"));

        given().when().get("/transfers/{id}", id)
                .then()
                .statusCode(200)
                .body("id", equalTo(id))
                .body("status", equalTo("CREATED"))
                .body("amount", equalTo(10.0f))
                .body("currency", equalTo("EUR"))
                .body("version", equalTo(1))
                .body("updatedAt", equalTo("2026-12-01T10:00:00Z"));
    }

    @Test
    void returns404ForUnknownTransfer() {
        given().when().get("/transfers/{id}", "does-not-exist")
                .then()
                .statusCode(404);
    }
}
