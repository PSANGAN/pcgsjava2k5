package com.pcgs.kafka.process.exception;

public class EventPublishTimeoutException extends EventPublishException {
    public EventPublishTimeoutException(String message, Throwable cause) {
        super(message, cause);
    }
}