package com.pcgs.kafka.process.exception;

/** Thrown when an event could not be written to Kafka. */

public class EventPublishException extends RuntimeException {
    public EventPublishException(String message, Throwable cause) {
        super(message, cause);
    }
}