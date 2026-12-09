package dev.varsha.transferstatus.service;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import dev.varsha.transferstatus.domain.TransferStatus;
import dev.varsha.transferstatus.event.TransferEvent;

/**
 * Applies transfer events to the read model, idempotently.
 *
 * <p>One SQL statement inserts the row or updates it only when the event's
 * version is higher than the stored one. Because the check and the write are a
 * single atomic statement, a duplicate or a late, older event cannot overwrite
 * newer state, even if two consumers raced on the same id.
 *
 * <p>Quarkus concept: {@code @Transactional} works as in Spring, but it is the
 * Jakarta annotation ({@code jakarta.transaction.Transactional}) handled by
 * Narayana, the transaction manager Quarkus ships with.
 */
@ApplicationScoped
public class TransferStatusService {

    private static final String UPSERT_IF_NEWER = """
            INSERT INTO transfer_status (id, status, amount, currency, version, updated_at)
            VALUES (:id, :status, :amount, :currency, :version, :updatedAt)
            ON CONFLICT (id) DO UPDATE
               SET status = EXCLUDED.status,
                   amount = EXCLUDED.amount,
                   currency = EXCLUDED.currency,
                   version = EXCLUDED.version,
                   updated_at = EXCLUDED.updated_at
             WHERE transfer_status.version < EXCLUDED.version
            """;

    @Transactional
    public ApplyOutcome apply(TransferEvent event) {
        int changedRows = TransferStatus.getEntityManager()
                .createNativeQuery(UPSERT_IF_NEWER)
                .setParameter("id", event.transferId())
                .setParameter("status", event.type().resultingStatus().name())
                .setParameter("amount", event.amount())
                .setParameter("currency", event.currency())
                .setParameter("version", event.version())
                .setParameter("updatedAt", OffsetDateTime.ofInstant(event.occurredAt(), ZoneOffset.UTC))
                .executeUpdate();
        return changedRows == 1 ? ApplyOutcome.APPLIED : ApplyOutcome.DUPLICATE;
    }
}
