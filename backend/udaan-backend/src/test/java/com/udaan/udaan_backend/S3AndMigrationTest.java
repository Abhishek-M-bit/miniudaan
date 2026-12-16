package com.udaan.udaan_backend;

import com.udaan.udaan_backend.service.ResourceNotFoundException;
import com.udaan.udaan_backend.service.storage.LocalMediaStorageService;
import com.udaan.udaan_backend.service.storage.MediaStorageException;
import com.udaan.udaan_backend.service.storage.MediaStorageService;
import com.udaan.udaan_backend.service.storage.S3MediaStorageProperties;
import com.udaan.udaan_backend.service.storage.S3MediaStorageService;
import com.udaan.udaan_backend.tools.LocalToS3MediaMigrator;
import com.udaan.udaan_backend.tools.LocalToS3MediaMigrator.MediaMigrationItem;
import com.udaan.udaan_backend.tools.LocalToS3MediaMigrator.MigrationOptions;
import com.udaan.udaan_backend.tools.LocalToS3MediaMigrator.MigrationReport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.AbortableInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class S3AndMigrationTest {

    private S3MediaStorageProperties r2Properties(String keyPrefix) {
        return new S3MediaStorageProperties(
                "s3",
                "https://account123.r2.cloudflarestorage.com",
                "auto",
                "udaan-private-media",
                "test-access-key",
                "test-secret-key",
                true,
                keyPrefix
        );
    }

    @Test
    void s3UploadUsesLogicalUuidKeyPrivateAccessAndOptionalPrefix() {
        S3Client s3Client = mock(S3Client.class);
        when(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenReturn(PutObjectResponse.builder().build());

        S3MediaStorageService service = new S3MediaStorageService(s3Client, r2Properties("prod"));
        MockMultipartFile mp3 = new MockMultipartFile(
                "file", "../../secret.mp3", "audio/mpeg", "ID3demo-audio".getBytes(StandardCharsets.US_ASCII)
        );

        String logicalKey = service.store(mp3, "audio", ".mp3");

        assertTrue(logicalKey.startsWith("audio/"));
        assertTrue(logicalKey.endsWith(".mp3"));
        assertFalse(logicalKey.contains("prod/"));
        assertFalse(logicalKey.contains("udaan-private-media"));

        ArgumentCaptor<PutObjectRequest> putCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(putCaptor.capture(), any(RequestBody.class));
        PutObjectRequest captured = putCaptor.getValue();
        assertEquals("udaan-private-media", captured.bucket());
        assertEquals("prod/" + logicalKey, captured.key());
        assertEquals("audio/mpeg", captured.contentType());
        assertNull(captured.acl(), "Uploaded objects must remain private by default without public ACLs");
    }

    @Test
    void s3LoadsFullStreamAndExactByteRangesSafely() throws Exception {
        S3Client s3Client = mock(S3Client.class);
        S3MediaStorageService service = new S3MediaStorageService(s3Client, r2Properties(""));

        byte[] fullBytes = "0123456789".getBytes(StandardCharsets.US_ASCII);
        GetObjectResponse fullMeta = GetObjectResponse.builder().contentLength((long) fullBytes.length).build();
        ResponseInputStream<GetObjectResponse> responseStream = new ResponseInputStream<>(
                fullMeta, AbortableInputStream.create(new ByteArrayInputStream(fullBytes))
        );
        when(s3Client.getObject(any(GetObjectRequest.class))).thenReturn(responseStream);

        Resource fullResource = service.loadAsResource("audio/track-1.mp3");
        assertEquals(10L, fullResource.contentLength());
        assertEquals("track-1.mp3", fullResource.getFilename());
        assertArrayEquals(fullBytes, fullResource.getInputStream().readAllBytes());

        byte[] sliceBytes = "4567".getBytes(StandardCharsets.US_ASCII);
        ResponseBytes<GetObjectResponse> rangeResp = ResponseBytes.fromByteArray(
                GetObjectResponse.builder().contentLength(4L).build(), sliceBytes
        );
        when(s3Client.getObjectAsBytes(any(GetObjectRequest.class))).thenReturn(rangeResp);

        Resource rangeResource = service.loadRangeAsResource("audio/track-1.mp3", 4L, 7L);
        assertArrayEquals(sliceBytes, rangeResource.getInputStream().readAllBytes());

        ArgumentCaptor<GetObjectRequest> reqCaptor = ArgumentCaptor.forClass(GetObjectRequest.class);
        verify(s3Client).getObjectAsBytes(reqCaptor.capture());
        assertEquals("bytes=4-7", reqCaptor.getValue().range());
    }

    @Test
    void s3HandlesMissingObjectsAndProviderFailuresWithoutSilentFallback() {
        S3Client s3Client = mock(S3Client.class);
        S3MediaStorageService service = new S3MediaStorageService(s3Client, r2Properties(""));

        when(s3Client.headObject(any(HeadObjectRequest.class)))
                .thenThrow(NoSuchKeyException.builder().message("Not found").build());
        assertFalse(service.exists("photos/missing.jpg"));

        when(s3Client.getObject(any(GetObjectRequest.class)))
                .thenThrow(NoSuchKeyException.builder().message("Missing").build());
        assertThrows(ResourceNotFoundException.class, () -> service.loadAsResource("photos/missing.jpg"));

        when(s3Client.deleteObject(any(DeleteObjectRequest.class)))
                .thenThrow(NoSuchKeyException.builder().message("Already deleted").build());
        assertDoesNotThrow(() -> service.deleteIfExists("photos/missing.jpg"));

        when(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenThrow(SdkClientException.builder().message("R2 unreachable").build());
        MockMultipartFile png = new MockMultipartFile("file", "p.png", "image/png", new byte[]{1, 2, 3});
        assertThrows(MediaStorageException.class, () -> service.store(png, "photos", ".png"));

        when(s3Client.getObjectAsBytes(any(GetObjectRequest.class)))
                .thenThrow(SdkClientException.builder().message("Timeout").build());
        assertThrows(MediaStorageException.class, () -> service.loadRangeAsResource("audio/a.mp3", 0, 5));
    }

    @Test
    void storagePropertiesValidationRejectsInvalidProvidersAndIncompleteS3Config() {
        assertThrows(IllegalStateException.class, () ->
                new S3MediaStorageProperties("azure", "", "us-east-1", "", "", "", true, "")
        );

        S3MediaStorageProperties missingBucket = new S3MediaStorageProperties(
                "s3", "", "us-east-1", "", "key", "secret", true, ""
        );
        assertThrows(IllegalStateException.class, missingBucket::validateForS3);

        S3MediaStorageProperties missingSecret = new S3MediaStorageProperties(
                "s3", "", "us-east-1", "bucket", "key", "", true, ""
        );
        assertThrows(IllegalStateException.class, missingSecret::validateForS3);

        S3MediaStorageProperties invalidEndpoint = new S3MediaStorageProperties(
                "s3", "ftp://invalid-endpoint", "auto", "bucket", "key", "secret", true, ""
        );
        assertThrows(IllegalStateException.class, invalidEndpoint::validateForS3);

        assertDoesNotThrow(() -> r2Properties("prod").validateForS3());
    }

    @Test
    void localStorageSupportsExistsAndByteRangesCleanly(@TempDir Path tempDir) throws Exception {
        LocalMediaStorageService local = new LocalMediaStorageService(tempDir.toString());
        MockMultipartFile audio = new MockMultipartFile(
                "file", "bandish.mp3", "audio/mpeg", "0123456789".getBytes(StandardCharsets.US_ASCII)
        );
        String key = local.store(audio, "audio", ".mp3");

        assertTrue(local.exists(key));
        Resource slice = local.loadRangeAsResource(key, 3L, 6L);
        assertEquals("3456", new String(slice.getInputStream().readAllBytes(), StandardCharsets.US_ASCII));

        local.deleteIfExists(key);
        assertFalse(local.exists(key));
    }

    @Test
    void migrationUtilitySupportsDryRunResumabilityVerificationAndPreservesLocalFiles(@TempDir Path tempDir) throws Exception {
        LocalMediaStorageService local = new LocalMediaStorageService(tempDir.toString());
        MediaStorageService targetCloud = mock(MediaStorageService.class);

        String key1 = "audio/11111111-1111-1111-1111-111111111111.mp3";
        String key2 = "photos/22222222-2222-2222-2222-222222222222.png";
        String missingLocalKey = "video/33333333-3333-3333-3333-333333333333.mp4";

        local.storeStream(key1, new ByteArrayInputStream("audio-bytes".getBytes(StandardCharsets.US_ASCII)), 11L, "audio/mpeg");
        local.storeStream(key2, new ByteArrayInputStream("png-bytes".getBytes(StandardCharsets.US_ASCII)), 9L, "image/png");

        when(targetCloud.exists(key1)).thenReturn(true);
        when(targetCloud.exists(key2)).thenReturn(false, false, true);

        List<MediaMigrationItem> items = List.of(
                new MediaMigrationItem(key1, "audio/mpeg", 11L),
                new MediaMigrationItem(key2, "image/png", 9L),
                new MediaMigrationItem(missingLocalKey, "video/mp4", 100L)
        );

        LocalToS3MediaMigrator migrator = new LocalToS3MediaMigrator(local, targetCloud);

        // 1. Dry-run never writes to cloud storage
        MigrationReport dryReport = migrator.migrate(items, MigrationOptions.dryRunDefault());
        assertTrue(dryReport.dryRun());
        assertEquals(3, dryReport.totalKeys());
        assertEquals(1, dryReport.alreadyPresentCount());
        assertEquals(1, dryReport.wouldUploadCount());
        assertEquals(0, dryReport.uploadedCount());
        assertEquals(List.of(missingLocalKey), dryReport.missingSourceKeys());
        verify(targetCloud, never()).storeStream(anyString(), any(), anyLong(), anyString());

        // 2. Resumable execute skips key1, uploads & verifies key2, and keeps local source files intact
        MigrationReport execReport = migrator.migrate(items, MigrationOptions.executeResumable());
        assertFalse(execReport.dryRun());
        assertEquals(1, execReport.alreadyPresentCount());
        assertEquals(1, execReport.uploadedCount());
        assertEquals(2, execReport.verifiedCount());
        assertEquals(List.of(missingLocalKey), execReport.missingSourceKeys());
        verify(targetCloud, times(1)).storeStream(eq(key2), any(), eq(9L), eq("image/png"));
        assertTrue(local.exists(key1));
        assertTrue(local.exists(key2));
    }
}
