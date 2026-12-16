package com.udaan.udaan_backend.service.storage;

/**
 * Thrown when a configured storage backend (such as S3-compatible object storage) fails or is misconfigured.
 */
public class MediaStorageException extends RuntimeException {

    public MediaStorageException(String message) {
        super(message);
    }

    public MediaStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
