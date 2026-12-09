package dev.varsha.transferstatus.event;

import dev.varsha.transferstatus.domain.Status;

/** Event types on transfers.events. The enum names are the JSON "type" values. */
public enum EventType {
    TransferCreated(Status.CREATED),
    TransferCompleted(Status.COMPLETED),
    TransferFailed(Status.FAILED);

    private final Status resultingStatus;

    EventType(Status resultingStatus) {
        this.resultingStatus = resultingStatus;
    }

    public Status resultingStatus() {
        return resultingStatus;
    }
}
