package com.udaan.udaan_backend.service.storage;

import java.util.Set;
import java.util.UUID;

/**
 * Validates logical portfolio storage keys to prevent traversal and enforce allowed folders.
 */
public final class StorageKeyValidator {

    public static final Set<String> ALLOWED_FOLDERS = Set.of("audio", "video", "photos");

    private StorageKeyValidator() {
    }

    public static String generateKey(String folder, String canonicalExtension) {
        if (folder == null || !ALLOWED_FOLDERS.contains(folder)) {
            throw new IllegalArgumentException("Invalid storage folder");
        }
        if (canonicalExtension == null || !canonicalExtension.startsWith(".")) {
            throw new IllegalArgumentException("Invalid file extension");
        }
        return folder + "/" + UUID.randomUUID() + canonicalExtension;
    }

    public static String validateStorageKey(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            throw new IllegalArgumentException("Invalid media storage key");
        }
        if (storageKey.contains("..") || storageKey.contains("\\") || storageKey.startsWith("/")) {
            throw new IllegalArgumentException("Invalid media storage key");
        }
        for (int i = 0; i < storageKey.length(); i++) {
            if (Character.isISOControl(storageKey.charAt(i))) {
                throw new IllegalArgumentException("Invalid media storage key");
            }
        }
        int slash = storageKey.indexOf('/');
        if (slash <= 0 || slash == storageKey.length() - 1) {
            throw new IllegalArgumentException("Invalid media storage key");
        }
        String folder = storageKey.substring(0, slash);
        String filename = storageKey.substring(slash + 1);
        if (!ALLOWED_FOLDERS.contains(folder) || filename.contains("/")) {
            throw new IllegalArgumentException("Invalid media storage key");
        }
        return storageKey;
    }
}
