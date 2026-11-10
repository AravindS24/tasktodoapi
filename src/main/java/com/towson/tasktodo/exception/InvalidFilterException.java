package com.towson.tasktodo.exception;

/** Thrown when the filters on GET /tasks contradict each other (returned as HTTP 400). */
public class InvalidFilterException extends RuntimeException {
    public InvalidFilterException(String message) {
        super(message);
    }
}
