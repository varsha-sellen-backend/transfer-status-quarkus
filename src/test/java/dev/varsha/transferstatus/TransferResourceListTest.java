package dev.varsha.transferstatus;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import java.time.Instant;

import jakarta.inject.Inject;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

/** Criterion 5: GET /transfers?status&limit with a capped limit and stable order. */
@QuarkusTest
class TransferResourceListTest {

    static final String PROBLEM_JSON = "application/problem+json";
    static final Instant T1 = Instant.parse("2026-12-01T10:00:00Z");
    static final Instant T2 = Instant.parse("2026-12-02T10:00:00Z");
    static final Instant T3 = Instant.parse("2026-12-03T10:00:00Z");

    @Inject
    TestTransfers transfers;

    @BeforeEach
    void seed() {
        transfers.deleteAll();
        transfers.insert("a", "COMPLETED", "1.00", "EUR", 2, T2);
        transfers.insert("b", "COMPLETED", "2.00", "EUR", 2, T2); // same time as "a": id breaks the tie
        transfers.insert("c", "COMPLETED", "3.00", "EUR", 2, T3);
        transfers.insert("d", "CREATED", "4.00", "EUR", 1, T1);
        transfers.insert("e", "FAILED", "5.00", "EUR", 2, T1);
    }

    @Test
    void filtersByStatusNewestFirstWithIdAsTieBreaker() {
        given().when().get("/transfers?status=COMPLETED")
                .then()
                .statusCode(200)
                .body("id", contains("c", "a", "b"));
    }

    @Test
    void appliesLimit() {
        given().when().get("/transfers?status=COMPLETED&limit=2")
                .then()
                .statusCode(200)
                .body("id", contains("c", "a"));
    }

    @Test
    void listsAllStatusesWhenNoStatusIsGiven() {
        given().when().get("/transfers")
                .then()
                .statusCode(200)
                .body("id", contains("c", "a", "b", "d", "e"));
    }

    @Test
    void defaultLimitIs20() {
        transfers.deleteAll();
        for (int i = 0; i < 25; i++) {
            transfers.insert(String.format("id-%02d", i), "CREATED", "1.00", "EUR", 1, T1);
        }
        given().when().get("/transfers")
                .then()
                .statusCode(200)
                .body("$", hasSize(20));
    }

    @Test
    void acceptsTheMaximumLimitOf100() {
        given().when().get("/transfers?limit=100").then().statusCode(200);
    }

    @Test
    void rejectsLimitAboveMaximum() {
        given().when().get("/transfers?limit=101")
                .then()
                .statusCode(400)
                .contentType(PROBLEM_JSON)
                .body("type", equalTo("urn:problem-type:invalid-query-parameter"))
                .body("title", equalTo("Invalid query parameter"))
                .body("detail", equalTo("limit must be an integer between 1 and 100"))
                .body("instance", equalTo("/transfers"));
    }

    @Test
    void rejectsZeroAndNonNumericLimit() {
        given().when().get("/transfers?limit=0").then().statusCode(400).contentType(PROBLEM_JSON);
        given().when().get("/transfers?limit=abc").then().statusCode(400).contentType(PROBLEM_JSON);
    }

    @Test
    void rejectsUnknownStatus() {
        given().when().get("/transfers?status=PENDING")
                .then()
                .statusCode(400)
                .contentType(PROBLEM_JSON)
                .body("detail", equalTo("status must be one of CREATED, COMPLETED, FAILED"));
    }
}
