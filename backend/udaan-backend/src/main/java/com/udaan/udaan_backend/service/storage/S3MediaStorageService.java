package com.udaan.udaan_backend.service.storage;

import com.udaan.udaan_backend.service.ResourceNotFoundException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.io.InputStream;

/**
 * Production S3-compatible MediaStorageService implementation (AWS S3, Cloudflare R2, MinIO, etc.).
 * Stores all objects privately (no public ACLs) using validated UUID keys and never exposes bucket details.
 */
@Service
@ConditionalOnProperty(name = "udaan.storage.provider", havingValue = "s3")
public class S3MediaStorageService implements MediaStorageService {

    private final S3Client s3Client;
    private final S3MediaStorageProperties properties;

    public S3MediaStorageService(S3Client s3Client, S3MediaStorageProperties properties) {
        properties.validateForS3();
        this.s3Client = s3Client;
        this.properties = properties;
    }

    @Override
    public String store(MultipartFile file, String folder, String canonicalExtension) {
        String storageKey = StorageKeyValidator.generateKey(folder, canonicalExtension);
        String contentType = file.getContentType() != null && !file.getContentType().isBlank()
                ? file.getContentType()
                : "application/octet-stream";

        try (InputStream inputStream = file.getInputStream()) {
            storeStream(storageKey, inputStream, file.getSize(), contentType);
            return storageKey;
        } catch (IOException ex) {
            throw new MediaStorageException("Failed to read uploaded file for object storage", ex);
        }
    }

    @Override
    public void storeStream(String storageKey, InputStream inputStream, long contentLength, String contentType) {
        String objectKey = resolveObjectKey(storageKey);
        String safeMime = contentType != null && !contentType.isBlank()
                ? contentType
                : "application/octet-stream";
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(properties.getBucket())
                .key(objectKey)
                .contentType(safeMime)
                .contentLength(contentLength)
                .build();
        try {
            s3Client.putObject(request, RequestBody.fromInputStream(inputStream, contentLength));
        } catch (SdkException ex) {
            throw new MediaStorageException("Failed to upload media object to cloud storage", ex);
        }
    }

    @Override
    public Resource loadAsResource(String storageKey) {
        String objectKey = resolveObjectKey(storageKey);
        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(properties.getBucket())
                .key(objectKey)
                .build();
        try {
            ResponseInputStream<GetObjectResponse> responseStream = s3Client.getObject(request);
            long contentLength = responseStream.response().contentLength() != null
                    ? responseStream.response().contentLength()
                    : -1L;
            String displayFilename = extractBasename(storageKey);
            return new S3StreamResource(responseStream, contentLength, displayFilename);
        } catch (NoSuchKeyException ex) {
            throw new ResourceNotFoundException("Media file not found");
        } catch (S3Exception ex) {
            if (ex.statusCode() == 404) {
                throw new ResourceNotFoundException("Media file not found");
            }
            throw new MediaStorageException("Failed to retrieve media object from cloud storage", ex);
        } catch (SdkException ex) {
            throw new MediaStorageException("Cloud object storage is temporarily unavailable", ex);
        }
    }

    @Override
    public Resource loadRangeAsResource(String storageKey, long start, long end) {
        if (start < 0 || end < start) {
            throw new IllegalArgumentException("Requested media range is invalid");
        }
        String objectKey = resolveObjectKey(storageKey);
        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(properties.getBucket())
                .key(objectKey)
                .range("bytes=" + start + "-" + end)
                .build();
        try {
            ResponseBytes<GetObjectResponse> bytes = s3Client.getObjectAsBytes(request);
            return new ByteArrayResource(bytes.asByteArray());
        } catch (NoSuchKeyException ex) {
            throw new ResourceNotFoundException("Media file not found");
        } catch (S3Exception ex) {
            if (ex.statusCode() == 404) {
                throw new ResourceNotFoundException("Media file not found");
            }
            if (ex.statusCode() == 416) {
                throw new IllegalArgumentException("Requested media range is not satisfiable");
            }
            throw new MediaStorageException("Failed to stream media byte range from cloud storage", ex);
        } catch (SdkException ex) {
            throw new MediaStorageException("Cloud object storage is temporarily unavailable", ex);
        }
    }

    @Override
    public boolean exists(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return false;
        }
        String objectKey = resolveObjectKey(storageKey);
        HeadObjectRequest request = HeadObjectRequest.builder()
                .bucket(properties.getBucket())
                .key(objectKey)
                .build();
        try {
            s3Client.headObject(request);
            return true;
        } catch (NoSuchKeyException ex) {
            return false;
        } catch (S3Exception ex) {
            if (ex.statusCode() == 404) {
                return false;
            }
            throw new MediaStorageException("Failed to verify media object in cloud storage", ex);
        } catch (SdkException ex) {
            throw new MediaStorageException("Cloud object storage is temporarily unavailable", ex);
        }
    }

    @Override
    public void deleteIfExists(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }
        String objectKey = resolveObjectKey(storageKey);
        DeleteObjectRequest request = DeleteObjectRequest.builder()
                .bucket(properties.getBucket())
                .key(objectKey)
                .build();
        try {
            s3Client.deleteObject(request);
        } catch (NoSuchKeyException ex) {
            // Object already removed; nothing to clean up.
        } catch (S3Exception ex) {
            if (ex.statusCode() == 404) {
                return;
            }
            throw new MediaStorageException("Failed to delete media object from cloud storage", ex);
        } catch (SdkException ex) {
            throw new MediaStorageException("Cloud object storage is temporarily unavailable", ex);
        }
    }

    public String resolveObjectKey(String storageKey) {
        String validKey = StorageKeyValidator.validateStorageKey(storageKey);
        String prefix = properties.getKeyPrefix();
        return prefix.isBlank() ? validKey : prefix + "/" + validKey;
    }

    private String extractBasename(String storageKey) {
        int slash = storageKey.lastIndexOf('/');
        return slash >= 0 ? storageKey.substring(slash + 1) : storageKey;
    }

    private static final class S3StreamResource extends InputStreamResource {
        private final long contentLength;
        private final String filename;

        private S3StreamResource(InputStream inputStream, long contentLength, String filename) {
            super(inputStream);
            this.contentLength = contentLength;
            this.filename = filename;
        }

        @Override
        public long contentLength() throws IOException {
            return contentLength >= 0 ? contentLength : super.contentLength();
        }

        @Override
        public String getFilename() {
            return filename;
        }
    }
}
