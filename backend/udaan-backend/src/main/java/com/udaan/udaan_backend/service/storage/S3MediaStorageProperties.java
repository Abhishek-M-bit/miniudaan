package com.udaan.udaan_backend.service.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;

/**
 * Reads S3-compatible storage settings strictly from Spring/environment properties
 * and validates provider configuration before constructing an S3 client.
 */
@Component
public class S3MediaStorageProperties {

    private final String provider;
    private final String endpoint;
    private final String region;
    private final String bucket;
    private final String accessKey;
    private final String secretKey;
    private final boolean pathStyleAccess;
    private final String keyPrefix;

    public S3MediaStorageProperties(
            @Value("${udaan.storage.provider:local}") String provider,
            @Value("${udaan.storage.s3.endpoint:}") String endpoint,
            @Value("${udaan.storage.s3.region:us-east-1}") String region,
            @Value("${udaan.storage.s3.bucket:}") String bucket,
            @Value("${udaan.storage.s3.access-key:}") String accessKey,
            @Value("${udaan.storage.s3.secret-key:}") String secretKey,
            @Value("${udaan.storage.s3.path-style-access:true}") boolean pathStyleAccess,
            @Value("${udaan.storage.s3.key-prefix:}") String keyPrefix) {
        this.provider = provider != null ? provider.trim().toLowerCase() : "local";
        if (!"local".equals(this.provider) && !"s3".equals(this.provider)) {
            throw new IllegalStateException(
                    "Invalid udaan.storage.provider='" + provider + "'. Supported values: local, s3"
            );
        }
        this.endpoint = endpoint != null ? endpoint.trim() : "";
        this.region = region != null ? region.trim() : "";
        this.bucket = bucket != null ? bucket.trim() : "";
        this.accessKey = accessKey != null ? accessKey.trim() : "";
        this.secretKey = secretKey != null ? secretKey.trim() : "";
        this.pathStyleAccess = pathStyleAccess;
        this.keyPrefix = normalizePrefix(keyPrefix);
    }

    public void validateForS3() {
        if (bucket.isBlank()) {
            throw new IllegalStateException("UDAAN_S3_BUCKET is required when udaan.storage.provider=s3");
        }
        if (region.isBlank()) {
            throw new IllegalStateException("UDAAN_S3_REGION is required when udaan.storage.provider=s3");
        }
        if (accessKey.isBlank() || secretKey.isBlank()) {
            throw new IllegalStateException(
                    "UDAAN_S3_ACCESS_KEY and UDAAN_S3_SECRET_KEY are required when udaan.storage.provider=s3"
            );
        }
        if (!endpoint.isBlank()) {
            URI uri = URI.create(endpoint);
            String scheme = uri.getScheme();
            if (scheme == null || (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme))
                    || uri.getHost() == null || uri.getHost().isBlank()) {
                throw new IllegalStateException("UDAAN_S3_ENDPOINT must be a valid http(s) URL");
            }
        }
    }

    private String normalizePrefix(String rawPrefix) {
        if (rawPrefix == null || rawPrefix.isBlank()) {
            return "";
        }
        String trimmed = rawPrefix.trim().replace('\\', '/');
        while (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1);
        }
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        if (trimmed.contains("..")) {
            throw new IllegalStateException("UDAAN_S3_KEY_PREFIX must not contain '..'");
        }
        return trimmed;
    }

    public String getProvider() { return provider; }
    public String getEndpoint() { return endpoint; }
    public String getRegion() { return region; }
    public String getBucket() { return bucket; }
    public String getAccessKey() { return accessKey; }
    public String getSecretKey() { return secretKey; }
    public boolean isPathStyleAccess() { return pathStyleAccess; }
    public String getKeyPrefix() { return keyPrefix; }
}
