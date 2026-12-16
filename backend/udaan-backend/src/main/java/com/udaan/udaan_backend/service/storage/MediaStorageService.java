package com.udaan.udaan_backend.service.storage;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

/**
 * Storage abstraction for singer portfolio media and profile photos.
 * Decouples portfolio business logic from local disk or S3-compatible cloud object storage.
 */
public interface MediaStorageService {

    /**
     * Stores an uploaded file under a generated unique key inside the requested logical folder.
     */
    String store(MultipartFile file, String folder, String canonicalExtension);

    /**
     * Stores a stream under an already-validated logical storageKey (e.g., for controlled media migration).
     */
    default void storeStream(String storageKey, InputStream inputStream, long contentLength, String contentType) {
        throw new UnsupportedOperationException("Direct stream storage is not implemented by this provider");
    }

    /**
     * Loads a previously stored media file as a readable resource.
     */
    Resource loadAsResource(String storageKey);

    /**
     * Loads a specific inclusive byte range [start, end] from a stored media object.
     */
    default Resource loadRangeAsResource(String storageKey, long start, long end) {
        return loadAsResource(storageKey);
    }

    /**
     * Checks whether an object exists under the specified storageKey.
     */
    default boolean exists(String storageKey) {
        return true;
    }

    /**
     * Deletes a stored object if it exists. Must only be called after authorization succeeds.
     */
    void deleteIfExists(String storageKey);
}
