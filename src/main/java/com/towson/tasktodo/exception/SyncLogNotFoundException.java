package com.towson.tasktodo.exception;

public class SyncLogNotFoundException extends RuntimeException {
    public SyncLogNotFoundException(Long id) {
        super("Sync log not found with id " + id);
    }
}
