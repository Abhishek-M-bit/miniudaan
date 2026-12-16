package com.udaan.udaan_backend.service;

/**
 * Thrown when an authenticated user attempts to modify or delete a record they do not own.
 */
public class ForbiddenOperationException extends RuntimeException {

    public ForbiddenOperationException(String message) {
        super(message);
    }
}
