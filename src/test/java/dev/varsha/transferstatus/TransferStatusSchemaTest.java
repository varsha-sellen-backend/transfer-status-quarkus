package dev.varsha.transferstatus;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.sql.Connection;
import java.sql.ResultSet;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.sql.DataSource;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

/** Criterion 2: Flyway creates the transfer_status table with the agreed columns. */
@QuarkusTest
class TransferStatusSchemaTest {

    @Inject
    DataSource dataSource;

    @Test
    void flywayCreatesTransferStatusTable() throws Exception {
        Map<String, String> columns = new LinkedHashMap<>();
        try (Connection c = dataSource.getConnection();
                ResultSet rs = c.getMetaData().getColumns(null, "public", "transfer_status", null)) {
            while (rs.next()) {
                columns.put(rs.getString("COLUMN_NAME"), rs.getString("TYPE_NAME"));
            }
        }
        assertEquals(Map.of(
                "id", "varchar",
                "status", "varchar",
                "amount", "numeric",
                "currency", "bpchar",
                "version", "int8",
                "updated_at", "timestamptz"), columns);
    }
}
