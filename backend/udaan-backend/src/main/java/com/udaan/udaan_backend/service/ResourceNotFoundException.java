package com.udaan.udaan_backend.service;

/**
 * Thrown when a requested domain record does not exist.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
