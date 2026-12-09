package dev.varsha.transferstatus.domain;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;

/**
 * Current status of one transfer (the read model).
 *
 * <p>Quarkus concept: Panache "active record". Extending PanacheEntityBase gives
 * the entity static query methods such as {@code findById} and {@code find},
 * so no separate Spring Data style repository interface is needed. Public
 * fields are fine here: Quarkus rewrites field access into getters and setters
 * at build time.
 */
@Entity
@Table(name = "transfer_status")
public class TransferStatus extends PanacheEntityBase {

    @Id
    @Column(length = 64)
    public String id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    public Status status;

    @Column(nullable = false, precision = 19, scale = 4)
    public BigDecimal amount;

    @Column(nullable = false, length = 3, columnDefinition = "bpchar(3)")
    public String currency;

    @Column(nullable = false)
    public long version;

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt;
}
