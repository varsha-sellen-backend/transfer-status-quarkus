package dev.varsha.transferstatus.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import dev.varsha.transferstatus.domain.TransferStatus;
import dev.varsha.transferstatus.event.TransferEvent;

/** Applies transfer events to the read model. */
@ApplicationScoped
public class TransferStatusService {

    @Transactional
    public void apply(TransferEvent event) {
        TransferStatus transfer = TransferStatus.findById(event.transferId());
        if (transfer == null) {
            transfer = new TransferStatus();
            transfer.id = event.transferId();
        }
        transfer.status = event.type().resultingStatus();
        transfer.amount = event.amount();
        transfer.currency = event.currency();
        transfer.version = event.version();
        transfer.updatedAt = event.occurredAt();
        transfer.persist();
    }
}
