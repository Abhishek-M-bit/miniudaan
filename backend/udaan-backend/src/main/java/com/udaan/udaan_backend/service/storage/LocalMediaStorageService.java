package com.udaan.udaan_backend.service.storage;

import com.udaan.udaan_backend.service.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

@Service
@ConditionalOnProperty(name = "udaan.storage.provider", havingValue = "local", matchIfMissing = true)
public class LocalMediaStorageService implements MediaStorageService {

    private final Path rootLocation;

    public LocalMediaStorageService(
            @Value("${udaan.storage.upload-dir:uploads/portfolio}") String uploadDir) {
        this.rootLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.rootLocation);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize portfolio media storage directory", ex);
        }
    }

    @Override
    public String store(MultipartFile file, String folder, String canonicalExtension) {
        String storageKey = StorageKeyValidator.generateKey(folder, canonicalExtension);
        Path target = resolveSafePath(storageKey);

        try {
            Files.createDirectories(target.getParent());
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return storageKey;
        } catch (IOException | RuntimeException ex) {
            deleteQuietly(target);
            if (ex instanceof RuntimeException runtimeEx) {
                throw runtimeEx;
            }
            throw new IllegalStateException("Failed to store uploaded media file", ex);
        }
    }

    @Override
    public void storeStream(String storageKey, InputStream inputStream, long contentLength, String contentType) {
        Path target = resolveSafePath(storageKey);
        try {
            Files.createDirectories(target.getParent());
            Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            deleteQuietly(target);
            throw new IllegalStateException("Failed to store media stream locally", ex);
        }
    }

    @Override
    public Resource loadAsResource(String storageKey) {
        Path filePath = resolveSafePath(storageKey);
        if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            throw new ResourceNotFoundException("Media file not found");
        }
        try {
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Media file is not readable");
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Media file not found");
        }
    }

    @Override
    public Resource loadRangeAsResource(String storageKey, long start, long end) {
        Path filePath = resolveSafePath(storageKey);
        if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            throw new ResourceNotFoundException("Media file not found");
        }
        try (SeekableByteChannel channel = Files.newByteChannel(filePath, StandardOpenOption.READ)) {
            long fileSize = channel.size();
            if (start < 0 || start >= fileSize || end < start) {
                throw new IllegalArgumentException("Requested media range is invalid");
            }
            long clampedEnd = Math.min(end, fileSize - 1);
            int length = (int) (clampedEnd - start + 1);
            byte[] buffer = new byte[length];
            ByteBuffer byteBuffer = ByteBuffer.wrap(buffer);
            channel.position(start);
            while (byteBuffer.hasRemaining()) {
                int read = channel.read(byteBuffer);
                if (read < 0) {
                    break;
                }
            }
            return new ByteArrayResource(buffer);
        } catch (IOException ex) {
            throw new MediaStorageException("Could not read requested media byte range", ex);
        }
    }

    @Override
    public boolean exists(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return false;
        }
        Path filePath = resolveSafePath(storageKey);
        return Files.exists(filePath) && Files.isRegularFile(filePath);
    }

    @Override
    public void deleteIfExists(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }
        Path filePath = resolveSafePath(storageKey);
        try {
            Files.deleteIfExists(filePath);
        } catch (IOException ex) {
            // Best-effort cleanup: deleting orphaned files should not mask primary error.
        }
    }

    public Path resolveSafePath(String storageKey) {
        String validKey = StorageKeyValidator.validateStorageKey(storageKey);
        Path resolved = rootLocation.resolve(validKey).normalize();
        if (!resolved.startsWith(rootLocation)) {
            throw new IllegalArgumentException("Invalid media path");
        }
        return resolved;
    }

    private void deleteQuietly(Path target) {
        if (target == null) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
            // Best-effort cleanup of partial write so callers still receive the storage error.
        }
    }
}
