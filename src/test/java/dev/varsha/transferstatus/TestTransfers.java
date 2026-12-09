package dev.varsha.transferstatus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import javax.sql.DataSource;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * Test helper that writes rows with plain JDBC, so tests do not depend on the
 * production code they are testing.
 */
@ApplicationScoped
public class TestTransfers {

    @Inject
    DataSource dataSource;

    public static String newId() {
        return "t-" + UUID.randomUUID();
    }

    public void insert(String id, String status, String amount, String currency, long version, Instant updatedAt) {
        String sql = "INSERT INTO transfer_status (id, status, amount, currency, version, updated_at) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, id);
            ps.setString(2, status);
            ps.setBigDecimal(3, new BigDecimal(amount));
            ps.setString(4, currency);
            ps.setLong(5, version);
            ps.setTimestamp(6, Timestamp.from(updatedAt));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public void deleteAll() {
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement("DELETE FROM transfer_status")) {
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Polls until the condition is true, or fails after the timeout. */
    public static void awaitTrue(Duration timeout, BooleanSupplier condition, String description) {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (System.nanoTime() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
        }
        throw new AssertionError("Timed out after " + timeout + " waiting for: " + description);
    }
}
