package dev.varsha.transferstatus;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItems;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

/** Criterion 7: health checks and event metrics. */
@QuarkusTest
class ObservabilityTest {

    static final Duration TIMEOUT = Duration.ofSeconds(20);

    @Inject
    TestKafka kafka;

    @Test
    void readinessIsUpAndCoversDatabaseAndKafka() {
        given().when().get("/q/health/ready")
                .then()
                .statusCode(200)
                .body("status", equalTo("UP"))
                .body("checks.name", hasItems(
                        "Database connections health check",
                        "SmallRye Reactive Messaging - readiness check"));
    }

    @Test
    void livenessIsUp() {
        given().when().get("/q/health/live")
                .then()
                .statusCode(200)
                .body("status", equalTo("UP"));
    }

    @Test
    void countsProcessedDuplicateAndRejectedEvents() {
        double processed = counter("processed");
        double duplicate = counter("duplicate");
        double rejected = counter("rejected");

        String id = TestTransfers.newId();
        String created = TestKafka.event("TransferCreated", id, 1, "10.00", "EUR", "2026-12-01T09:00:00Z");
        kafka.send(id, created);
        kafka.send(id, created);
        kafka.send("bad-" + id, "not json");

        TestTransfers.awaitTrue(TIMEOUT,
                () -> counter("processed") == processed + 1
                        && counter("duplicate") == duplicate + 1
                        && counter("rejected") == rejected + 1,
                "one processed, one duplicate and one rejected event to be counted");
        assertEquals(processed + 1, counter("processed"));
        assertEquals(duplicate + 1, counter("duplicate"));
        assertEquals(rejected + 1, counter("rejected"));
    }

    /** Reads transfer_events_total{outcome="..."} from the Prometheus endpoint; 0 if absent. */
    static double counter(String outcome) {
        String metrics = given().when().get("/q/metrics").then().statusCode(200).extract().asString();
        Pattern line = Pattern.compile(
                "^transfer_events_total\\{[^}]*outcome=\"" + outcome + "\"[^}]*\\} ([0-9.eE+-]+)$",
                Pattern.MULTILINE);
        Matcher m = line.matcher(metrics);
        return m.find() ? Double.parseDouble(m.group(1)) : 0.0;
    }
}
