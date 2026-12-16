package com.udaan.udaan_backend.service;

/**
 * Thrown when an operation conflicts with existing state (e.g., duplicate application).
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
