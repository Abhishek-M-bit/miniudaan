package com.udaan.udaan_backend.tools;

import com.udaan.udaan_backend.service.storage.LocalMediaStorageService;
import com.udaan.udaan_backend.service.storage.MediaStorageService;
import com.udaan.udaan_backend.service.storage.StorageKeyValidator;
import org.springframework.core.io.Resource;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reusable, idempotent migration engine copying local portfolio media to S3-compatible storage.
 * Preserves all database storage keys and never modifies, renames, moves, or deletes local files.
 */
public class LocalToS3MediaMigrator {

    private final LocalMediaStorageService sourceLocal;
    private final MediaStorageService targetCloud;

    public LocalToS3MediaMigrator(LocalMediaStorageService sourceLocal, MediaStorageService targetCloud) {
        this.sourceLocal = sourceLocal;
        this.targetCloud = targetCloud;
    }

    public MigrationReport migrate(List<MediaMigrationItem> items, MigrationOptions options) {
        List<MediaMigrationItem> deduplicated = deduplicate(items);

        int wouldUpload = 0;
        int alreadyPresent = 0;
        int uploaded = 0;
        int verified = 0;
        List<String> missingSource = new ArrayList<>();
        List<String> failedItems = new ArrayList<>();

        for (MediaMigrationItem item : deduplicated) {
            String key = item.storageKey();
            try {
                StorageKeyValidator.validateStorageKey(key);
                if (!sourceLocal.exists(key)) {
                    missingSource.add(key);
                    continue;
                }

                if (options.skipExisting() && targetCloud.exists(key)) {
                    alreadyPresent++;
                    if (options.verifyAfterUpload()) {
                        verified++;
                    }
                    continue;
                }

                if (options.verifyOnly()) {
                    failedItems.add(key + ": not found in target cloud storage");
                    continue;
                }

                if (options.dryRun()) {
                    wouldUpload++;
                    continue;
                }

                Resource localResource = sourceLocal.loadAsResource(key);
                long length = item.fileSize() != null && item.fileSize() >= 0
                        ? item.fileSize()
                        : localResource.contentLength();

                try (InputStream is = localResource.getInputStream()) {
                    targetCloud.storeStream(key, is, length, item.contentType());
                }
                uploaded++;

                if (options.verifyAfterUpload()) {
                    if (targetCloud.exists(key)) {
                        verified++;
                    } else {
                        failedItems.add(key + ": upload completed but verification HEAD check failed");
                    }
                }
            } catch (Exception ex) {
                failedItems.add(key + ": " + ex.getMessage());
            }
        }

        return new MigrationReport(
                options.dryRun(),
                options.verifyOnly(),
                deduplicated.size(),
                wouldUpload,
                alreadyPresent,
                uploaded,
                verified,
                List.copyOf(missingSource),
                List.copyOf(failedItems)
        );
    }

    private List<MediaMigrationItem> deduplicate(List<MediaMigrationItem> items) {
        if (items == null || items.isEmpty()) {
            return List.of();
        }
        Map<String, MediaMigrationItem> unique = new LinkedHashMap<>();
        for (MediaMigrationItem item : items) {
            if (item == null || item.storageKey() == null || item.storageKey().isBlank()) {
                continue;
            }
            unique.putIfAbsent(item.storageKey().trim(), item);
        }
        return List.copyOf(unique.values());
    }

    public record MediaMigrationItem(String storageKey, String contentType, Long fileSize) {}

    public record MigrationOptions(boolean dryRun, boolean verifyOnly, boolean skipExisting, boolean verifyAfterUpload) {
        public static MigrationOptions dryRunDefault() {
            return new MigrationOptions(true, false, true, true);
        }

        public static MigrationOptions executeResumable() {
            return new MigrationOptions(false, false, true, true);
        }

        public static MigrationOptions verifyTargetOnly() {
            return new MigrationOptions(false, true, true, true);
        }
    }

    public record MigrationReport(
            boolean dryRun,
            boolean verifyOnly,
            int totalKeys,
            int wouldUploadCount,
            int alreadyPresentCount,
            int uploadedCount,
            int verifiedCount,
            List<String> missingSourceKeys,
            List<String> failedItems
    ) {
        public boolean hasErrors() {
            return !missingSourceKeys.isEmpty() || !failedItems.isEmpty();
        }
    }
}
