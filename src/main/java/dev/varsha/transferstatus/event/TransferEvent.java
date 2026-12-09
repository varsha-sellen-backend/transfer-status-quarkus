package dev.varsha.transferstatus.event;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * One event from transfers.events. All three types share this shape; only
 * TransferFailed uses {@code reason}, which is accepted but not stored.
 */
public record TransferEvent(
        @NotNull EventType type,
        @NotBlank @Size(max = 64) String transferId,
        @NotNull @Positive Long version,
        @NotNull @Positive @Digits(integer = 15, fraction = 4) BigDecimal amount,
        @NotNull String currency,
        @NotNull Instant occurredAt,
        String reason) {
}
