package dev.varsha.transferstatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;

import dev.varsha.transferstatus.domain.Status;
import dev.varsha.transferstatus.domain.TransferStatus;
import io.quarkus.test.junit.QuarkusTest;

/** Criterion 2: the Panache entity maps every column of transfer_status. */
@QuarkusTest
class TransferStatusEntityTest {

    @Inject
    TestTransfers transfers;

    @Test
    void readsAllColumnsThroughPanache() {
        String id = TestTransfers.newId();
        Instant updatedAt = Instant.parse("2026-12-01T10:15:30Z");
        transfers.insert(id, "COMPLETED", "125.5000", "EUR", 3, updatedAt);

        TransferStatus found = TransferStatus.findById(id);

        assertNotNull(found);
        assertEquals(Status.COMPLETED, found.status);
        assertEquals(0, new BigDecimal("125.50").compareTo(found.amount));
        assertEquals("EUR", found.currency);
        assertEquals(3L, found.version);
        assertEquals(updatedAt, found.updatedAt.truncatedTo(ChronoUnit.SECONDS));
    }
}
