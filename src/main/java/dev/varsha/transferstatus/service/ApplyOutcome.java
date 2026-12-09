package dev.varsha.transferstatus.service;

/** What applying one event did to the read model. */
public enum ApplyOutcome {
    /** The event was newer than the stored state and was stored. */
    APPLIED,
    /** The stored version was the same or newer; nothing changed. */
    DUPLICATE
}
