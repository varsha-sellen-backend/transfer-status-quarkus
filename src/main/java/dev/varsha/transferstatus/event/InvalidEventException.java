package dev.varsha.transferstatus.event;

/** An event that can never be processed. Its message becomes the dead letter reason. */
public class InvalidEventException extends RuntimeException {

    public InvalidEventException(String message) {
        super(message);
    }
}
