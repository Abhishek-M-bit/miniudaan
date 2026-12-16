package com.udaan.udaan_backend;

import com.udaan.udaan_backend.entity.MediaType;
import com.udaan.udaan_backend.service.storage.LocalMediaStorageService;
import com.udaan.udaan_backend.service.storage.MediaValidationService;
import com.udaan.udaan_backend.service.storage.MediaValidationService.ValidatedUpload;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class MediaValidationAndStorageTest {

    private final MediaValidationService validationService = new MediaValidationService(
            20L * 1024 * 1024,
            100L * 1024 * 1024,
            5L * 1024 * 1024
    );

    @Test
    void acceptsValidMp3WavMp4AndPngSignatures() {
        byte[] mp3Header = new byte[]{'I', 'D', '3', 0x04, 0x00, 0x00, 0x00, 0x00};
        MockMultipartFile mp3 = new MockMultipartFile("file", "song.mp3", "audio/mpeg", mp3Header);
        ValidatedUpload audioRes = validationService.validateMediaUpload(mp3, MediaType.AUDIO);
        assertEquals(".mp3", audioRes.canonicalExtension());
        assertEquals("audio/mpeg", audioRes.canonicalContentType());

        byte[] wavHeader = new byte[]{'R', 'I', 'F', 'F', 0x24, 0, 0, 0, 'W', 'A', 'V', 'E', 'f', 'm', 't', ' '};
        MockMultipartFile wav = new MockMultipartFile("file", "vocal.wav", "audio/wav", wavHeader);
        ValidatedUpload wavRes = validationService.validateMediaUpload(wav, MediaType.AUDIO);
        assertEquals(".wav", wavRes.canonicalExtension());

        byte[] mp4Header = new byte[]{0, 0, 0, 0x18, 'f', 't', 'y', 'p', 'm', 'p', '4', '2'};
        MockMultipartFile mp4 = new MockMultipartFile("file", "stage.mp4", "video/mp4", mp4Header);
        ValidatedUpload videoRes = validationService.validateMediaUpload(mp4, MediaType.VIDEO);
        assertEquals(".mp4", videoRes.canonicalExtension());

        byte[] pngHeader = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0};
        MockMultipartFile png = new MockMultipartFile("file", "avatar.png", "image/png", pngHeader);
        ValidatedUpload photoRes = validationService.validatePhotoUpload(png);
        assertEquals(".png", photoRes.canonicalExtension());
    }

    @Test
    void rejectsExecutablesSpoofedExtensionsAndUnsupportedFormats() {
        MockMultipartFile exe = new MockMultipartFile(
                "file", "malware.exe", "application/octet-stream", new byte[]{'M', 'Z', 0x00, 0x01}
        );
        assertThrows(IllegalArgumentException.class, () -> validationService.validateMediaUpload(exe, MediaType.AUDIO));

        MockMultipartFile spoofedMp3 = new MockMultipartFile(
                "file", "fake.mp3", "audio/mpeg", "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8)
        );
        assertThrows(IllegalArgumentException.class, () -> validationService.validateMediaUpload(spoofedMp3, MediaType.AUDIO));

        MockMultipartFile svgPhoto = new MockMultipartFile(
                "file", "avatar.svg", "image/svg+xml", "<svg></svg>".getBytes(StandardCharsets.UTF_8)
        );
        assertThrows(IllegalArgumentException.class, () -> validationService.validatePhotoUpload(svgPhoto));
    }

    @Test
    void acceptsLegitimateM4aMovWebmJpgWebpAndRejectsMismatchedBrandsOrMissingMime() {
        byte[] m4aHeader = new byte[]{0, 0, 0, 0x18, 'f', 't', 'y', 'p', 'M', '4', 'A', ' '};
        MockMultipartFile m4a = new MockMultipartFile("file", "vocal.m4a", "audio/mp4", m4aHeader);
        assertEquals(".m4a", validationService.validateMediaUpload(m4a, MediaType.AUDIO).canonicalExtension());

        byte[] movFtypHeader = new byte[]{0, 0, 0, 0x14, 'f', 't', 'y', 'p', 'q', 't', ' ', ' '};
        MockMultipartFile mov = new MockMultipartFile("file", "stage.mov", "video/quicktime", movFtypHeader);
        assertEquals(".mov", validationService.validateMediaUpload(mov, MediaType.VIDEO).canonicalExtension());

        byte[] movMoovHeader = new byte[]{0, 0, 0, 0x20, 'm', 'o', 'o', 'v'};
        MockMultipartFile classicMov = new MockMultipartFile("file", "recital.mov", "video/quicktime", movMoovHeader);
        assertEquals(".mov", validationService.validateMediaUpload(classicMov, MediaType.VIDEO).canonicalExtension());

        byte[] webmHeader = new byte[]{0x1A, 0x45, (byte) 0xDF, (byte) 0xA3, 0x01, 0x00, 0x00, 0x00};
        MockMultipartFile webm = new MockMultipartFile("file", "clip.webm", "video/webm", webmHeader);
        assertEquals(".webm", validationService.validateMediaUpload(webm, MediaType.VIDEO).canonicalExtension());

        byte[] jpgHeader = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};
        MockMultipartFile jpg = new MockMultipartFile("file", "portrait.jpg", "image/jpeg", jpgHeader);
        assertEquals(".jpg", validationService.validatePhotoUpload(jpg).canonicalExtension());

        byte[] webpHeader = new byte[]{'R', 'I', 'F', 'F', 0x20, 0, 0, 0, 'W', 'E', 'B', 'P'};
        MockMultipartFile webp = new MockMultipartFile("file", "portrait.webp", "image/webp", webpHeader);
        assertEquals(".webp", validationService.validatePhotoUpload(webp).canonicalExtension());

        byte[] mpegSyncMp3 = new byte[]{(byte) 0xFF, (byte) 0xFB, (byte) 0x90, 0x64};
        MockMultipartFile rawMp3 = new MockMultipartFile("file", "raw.mp3", "audio/mpeg", mpegSyncMp3);
        assertEquals(".mp3", validationService.validateMediaUpload(rawMp3, MediaType.AUDIO).canonicalExtension());

        // Missing MIME must be rejected
        MockMultipartFile missingMime = new MockMultipartFile("file", "song.mp3", null, new byte[]{'I', 'D', '3', 4, 0, 0});
        assertThrows(IllegalArgumentException.class, () -> validationService.validateMediaUpload(missingMime, MediaType.AUDIO));

        // Brand mismatch (.mov payload masquerading as .mp4 or .m4a)
        MockMultipartFile movAsMp4 = new MockMultipartFile("file", "fake.mp4", "video/mp4", movFtypHeader);
        assertThrows(IllegalArgumentException.class, () -> validationService.validateMediaUpload(movAsMp4, MediaType.VIDEO));

        // Bogus 0xFF 0xFF frame sync masquerading as .mp3
        MockMultipartFile bogusMp3 = new MockMultipartFile("file", "bogus.mp3", "audio/mpeg", new byte[]{(byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF});
        assertThrows(IllegalArgumentException.class, () -> validationService.validateMediaUpload(bogusMp3, MediaType.AUDIO));

        // ELF executable binary renamed to .mp3
        MockMultipartFile elfAsMp3 = new MockMultipartFile("file", "elf.mp3", "audio/mpeg", new byte[]{0x7F, 'E', 'L', 'F', 0x02});
        assertThrows(IllegalArgumentException.class, () -> validationService.validateMediaUpload(elfAsMp3, MediaType.AUDIO));

        // JPEG bytes renamed to .png
        MockMultipartFile jpgAsPng = new MockMultipartFile("file", "fake.png", "image/png", jpgHeader);
        assertThrows(IllegalArgumentException.class, () -> validationService.validatePhotoUpload(jpgAsPng));
    }

    @Test
    void rejectsOversizedAudioAndVideoFiles() {
        MultipartFile oversizedAudio = new FakeSizedMultipartFile(
                "big.mp3", "audio/mpeg", 21L * 1024 * 1024, new byte[]{'I', 'D', '3', 4, 0, 0, 0, 0}
        );
        IllegalArgumentException audioEx = assertThrows(
                IllegalArgumentException.class,
                () -> validationService.validateMediaUpload(oversizedAudio, MediaType.AUDIO)
        );
        assertTrue(audioEx.getMessage().contains("20 MB"));

        MultipartFile oversizedVideo = new FakeSizedMultipartFile(
                "big.mp4", "video/mp4", 101L * 1024 * 1024, new byte[]{0, 0, 0, 0x18, 'f', 't', 'y', 'p'}
        );
        IllegalArgumentException videoEx = assertThrows(
                IllegalArgumentException.class,
                () -> validationService.validateMediaUpload(oversizedVideo, MediaType.VIDEO)
        );
        assertTrue(videoEx.getMessage().contains("100 MB"));
    }

    @Test
    void validatesExternalVideoUrlsSafely() {
        assertEquals(
                "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                validationService.validateExternalVideoUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        );
        assertEquals(
                "https://youtu.be/dQw4w9WgXcQ",
                validationService.validateExternalVideoUrl("https://youtu.be/dQw4w9WgXcQ")
        );
        assertEquals(
                "https://www.youtube.com/shorts/dQw4w9WgXcQ",
                validationService.validateExternalVideoUrl("https://www.youtube.com/shorts/dQw4w9WgXcQ")
        );
        assertEquals(
                "https://vimeo.com/123456789",
                validationService.validateExternalVideoUrl("https://vimeo.com/123456789")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> validationService.validateExternalVideoUrl("http://www.youtube.com/watch?v=dQw4w9WgXcQ")
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> validationService.validateExternalVideoUrl("https://evil.example.com/payload")
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> validationService.validateExternalVideoUrl("javascript:alert(1)")
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> validationService.validateExternalVideoUrl("https://user:pass@www.youtube.com/watch?v=dQw4w9WgXcQ")
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> validationService.validateExternalVideoUrl("https://www.youtube.com:8443/watch?v=dQw4w9WgXcQ")
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> validationService.validateExternalVideoUrl("https://www.youtube.com/results?search_query=classical")
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> validationService.validateExternalVideoUrl("https://www.youtube.com/@someartist")
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> validationService.validateExternalVideoUrl("https://vimeo.com/channels/staffpicks")
        );
    }

    @Test
    void failedFileWriteDeletesPartialFileWithoutLeavingOrphans(@TempDir Path tempDir) throws IOException {
        LocalMediaStorageService storage = new LocalMediaStorageService(tempDir.toString());
        MultipartFile brokenUpload = new FailingStreamMultipartFile("track.mp3", "audio/mpeg", 1024L);

        assertThrows(
                IllegalStateException.class,
                () -> storage.store(brokenUpload, "audio", ".mp3")
        );

        try (Stream<Path> walk = Files.walk(tempDir)) {
            List<Path> remainingFiles = walk.filter(Files::isRegularFile).toList();
            assertTrue(remainingFiles.isEmpty(), "Partial file should be deleted on write failure");
        }
    }

    @Test
    void localStorageGeneratesUuidKeyBlocksTraversalAndDeletesCleanly(@TempDir Path tempDir) {
        LocalMediaStorageService storage = new LocalMediaStorageService(tempDir.toString());
        byte[] mp3Header = new byte[]{'I', 'D', '3', 0x04, 0x00, 0x00, 0x00, 0x00};
        MockMultipartFile file = new MockMultipartFile("file", "../../evil.mp3", "audio/mpeg", mp3Header);

        String key = storage.store(file, "audio", ".mp3");
        assertTrue(key.startsWith("audio/"));
        assertTrue(key.endsWith(".mp3"));
        assertFalse(key.contains(".."));

        Resource loaded = storage.loadAsResource(key);
        assertTrue(loaded.exists());

        assertThrows(IllegalArgumentException.class, () -> storage.loadAsResource("../secret.txt"));

        storage.deleteIfExists(key);
        assertFalse(java.nio.file.Files.exists(tempDir.resolve(key)));
    }

    private static final class FakeSizedMultipartFile implements MultipartFile {
        private final String originalFilename;
        private final String contentType;
        private final long size;
        private final byte[] header;

        private FakeSizedMultipartFile(String originalFilename, String contentType, long size, byte[] header) {
            this.originalFilename = originalFilename;
            this.contentType = contentType;
            this.size = size;
            this.header = header;
        }

        @Override public String getName() { return "file"; }
        @Override public String getOriginalFilename() { return originalFilename; }
        @Override public String getContentType() { return contentType; }
        @Override public boolean isEmpty() { return size == 0; }
        @Override public long getSize() { return size; }
        @Override public byte[] getBytes() { return header; }
        @Override public InputStream getInputStream() { return new ByteArrayInputStream(header); }
        @Override public void transferTo(java.io.File dest) throws IOException {}
    }

    private static final class FailingStreamMultipartFile implements MultipartFile {
        private final String originalFilename;
        private final String contentType;
        private final long size;

        private FailingStreamMultipartFile(String originalFilename, String contentType, long size) {
            this.originalFilename = originalFilename;
            this.contentType = contentType;
            this.size = size;
        }

        @Override public String getName() { return "file"; }
        @Override public String getOriginalFilename() { return originalFilename; }
        @Override public String getContentType() { return contentType; }
        @Override public boolean isEmpty() { return false; }
        @Override public long getSize() { return size; }
        @Override public byte[] getBytes() throws IOException { throw new IOException("Simulated failure"); }
        @Override public void transferTo(java.io.File dest) throws IOException { throw new IOException("Simulated failure"); }

        @Override
        public InputStream getInputStream() {
            return new InputStream() {
                private int count = 0;

                @Override
                public int read() throws IOException {
                    if (count < 4) {
                        count++;
                        return 'I';
                    }
                    throw new IOException("Simulated stream interruption after partial write");
                }
            };
        }
    }
}
