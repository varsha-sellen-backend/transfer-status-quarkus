package dev.varsha.transferstatus.api;

import java.math.BigDecimal;
import java.time.Instant;

import dev.varsha.transferstatus.domain.Status;
import dev.varsha.transferstatus.domain.TransferStatus;

/** JSON representation of a transfer's status. Keeps the entity out of the API. */
public record TransferView(String id, Status status, BigDecimal amount, String currency, long version,
        Instant updatedAt) {

    static TransferView from(TransferStatus t) {
        return new TransferView(t.id, t.status, t.amount, t.currency, t.version, t.updatedAt);
    }
}
