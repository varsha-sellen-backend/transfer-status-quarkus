package dev.varsha.transferstatus;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

/** Criterion 6: every error is an RFC 7807 application/problem+json response. */
@QuarkusTest
class ProblemResponseTest {

    static final String PROBLEM_JSON = "application/problem+json";

    /** Test-only endpoint that fails with an unexpected exception. */
    @Path("/test-only/boom")
    public static class BoomResource {
        @GET
        public String boom() {
            throw new IllegalStateException("secret internal detail");
        }
    }

    @Test
    void unknownTransferIsA404Problem() {
        given().when().get("/transfers/{id}", "missing-id")
                .then()
                .statusCode(404)
                .contentType(PROBLEM_JSON)
                .body("type", equalTo("urn:problem-type:transfer-not-found"))
                .body("title", equalTo("Transfer not found"))
                .body("status", equalTo(404))
                .body("detail", equalTo("No transfer with id 'missing-id'"))
                .body("instance", equalTo("/transfers/missing-id"));
    }

    @Test
    void unknownPathIsA404Problem() {
        given().when().get("/no-such-path")
                .then()
                .statusCode(404)
                .contentType(PROBLEM_JSON)
                .body("type", equalTo("about:blank"))
                .body("title", equalTo("Not Found"))
                .body("instance", equalTo("/no-such-path"));
    }

    @Test
    void wrongMethodIsA405Problem() {
        given().when().delete("/transfers/{id}", "any")
                .then()
                .statusCode(405)
                .contentType(PROBLEM_JSON)
                .body("type", equalTo("about:blank"))
                .body("title", equalTo("Method Not Allowed"))
                .body("status", equalTo(405))
                .body("instance", equalTo("/transfers/any"));
    }

    @Test
    void unexpectedErrorIsA500ProblemWithoutInternalDetails() {
        given().when().get("/test-only/boom")
                .then()
                .statusCode(500)
                .contentType(PROBLEM_JSON)
                .body("type", equalTo("about:blank"))
                .body("title", equalTo("Internal Server Error"))
                .body("status", equalTo(500))
                .body(not(containsString("secret internal detail")));
    }
}
