package com.udaan.udaan_backend.service.storage;

import com.udaan.udaan_backend.entity.MediaType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class MediaValidationService {

    private static final Set<String> MP4_BRANDS = Set.of(
            "isom", "iso2", "iso5", "iso6", "mp41", "mp42", "avc1", "M4V ", "mp71", "dash", "MSNV", "f4v "
    );
    private static final Set<String> M4A_BRANDS = Set.of(
            "M4A ", "M4B ", "mp42", "isom", "iso2", "3gp4"
    );
    private static final Set<String> QUICKTIME_CLASSIC_ATOMS = Set.of(
            "moov", "mdat", "wide", "free", "skip", "pnot"
    );

    private static final Set<String> EXECUTABLE_EXTENSIONS = Set.of(
            ".exe", ".bat", ".cmd", ".sh", ".ps1", ".msi", ".dll", ".jar", ".class",
            ".js", ".mjs", ".vbs", ".html", ".htm", ".svg", ".php", ".py", ".pl"
    );

    private static final Map<String, Set<String>> AUDIO_TYPES = Map.of(
            ".mp3", Set.of("audio/mpeg", "audio/mp3"),
            ".wav", Set.of("audio/wav", "audio/x-wav", "audio/wave", "audio/vnd.wave"),
            ".m4a", Set.of("audio/mp4", "audio/x-m4a", "audio/m4a", "audio/aac")
    );

    private static final Map<String, Set<String>> VIDEO_TYPES = Map.of(
            ".mp4", Set.of("video/mp4"),
            ".webm", Set.of("video/webm"),
            ".mov", Set.of("video/quicktime")
    );

    private static final Map<String, Set<String>> PHOTO_TYPES = Map.of(
            ".jpg", Set.of("image/jpeg", "image/jpg"),
            ".jpeg", Set.of("image/jpeg", "image/jpg"),
            ".png", Set.of("image/png"),
            ".webp", Set.of("image/webp")
    );

    private static final Map<String, String> CANONICAL_MIME = Map.ofEntries(
            Map.entry(".mp3", "audio/mpeg"),
            Map.entry(".wav", "audio/wav"),
            Map.entry(".m4a", "audio/mp4"),
            Map.entry(".mp4", "video/mp4"),
            Map.entry(".webm", "video/webm"),
            Map.entry(".mov", "video/quicktime"),
            Map.entry(".jpg", "image/jpeg"),
            Map.entry(".jpeg", "image/jpeg"),
            Map.entry(".png", "image/png"),
            Map.entry(".webp", "image/webp")
    );

    private static final Pattern YOUTUBE_ID_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]{6,20}$");
    private static final Pattern YOUTUBE_PATH_ID_PATTERN = Pattern.compile("^/(?:embed|shorts)/([a-zA-Z0-9_-]{6,20})/?$");
    private static final Pattern YOUTU_BE_PATH_PATTERN = Pattern.compile("^/([a-zA-Z0-9_-]{6,20})/?$");
    private static final Pattern VIMEO_PATH_PATTERN = Pattern.compile("^/(\\d{5,15})/?$");
    private static final Pattern VIMEO_PLAYER_PATH_PATTERN = Pattern.compile("^/video/(\\d{5,15})/?$");

    private static final Set<String> ALLOWED_EXTERNAL_VIDEO_HOSTS = Set.of(
            "youtube.com",
            "www.youtube.com",
            "m.youtube.com",
            "youtu.be",
            "vimeo.com",
            "www.vimeo.com",
            "player.vimeo.com"
    );

    private final long maxAudioBytes;
    private final long maxVideoBytes;
    private final long maxPhotoBytes;

    public MediaValidationService(
            @Value("${udaan.upload.max-audio-bytes:20971520}") long maxAudioBytes,
            @Value("${udaan.upload.max-video-bytes:104857600}") long maxVideoBytes,
            @Value("${udaan.upload.max-photo-bytes:5242880}") long maxPhotoBytes) {
        this.maxAudioBytes = maxAudioBytes;
        this.maxVideoBytes = maxVideoBytes;
        this.maxPhotoBytes = maxPhotoBytes;
    }

    public ValidatedUpload validateMediaUpload(MultipartFile file, MediaType mediaType) {
        if (mediaType == null) {
            throw new IllegalArgumentException("Media type is required (AUDIO or VIDEO)");
        }
        if (mediaType == MediaType.AUDIO) {
            return validateFile(file, AUDIO_TYPES, maxAudioBytes, "audio", "MP3, WAV, or M4A");
        }
        return validateFile(file, VIDEO_TYPES, maxVideoBytes, "video", "MP4, WebM, or MOV");
    }

    public ValidatedUpload validatePhotoUpload(MultipartFile file) {
        return validateFile(file, PHOTO_TYPES, maxPhotoBytes, "photo", "JPG, PNG, or WebP");
    }

    public String validateExternalVideoUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new IllegalArgumentException("Video URL is required");
        }
        String trimmed = rawUrl.trim();
        final URI uri;
        try {
            uri = URI.create(trimmed);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Please enter a valid YouTube or Vimeo HTTPS URL");
        }

        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (scheme == null || !"https".equalsIgnoreCase(scheme) || host == null) {
            throw new IllegalArgumentException("External video links must use https://");
        }
        if (uri.getRawUserInfo() != null) {
            throw new IllegalArgumentException("External video links must not contain user credentials");
        }
        if (uri.getPort() != -1) {
            throw new IllegalArgumentException("External video links must not specify a custom port");
        }

        String normalizedHost = host.toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTERNAL_VIDEO_HOSTS.contains(normalizedHost)) {
            throw new IllegalArgumentException(
                    "Only YouTube or Vimeo HTTPS video links are supported for external videos"
            );
        }

        String path = uri.getPath() != null ? uri.getPath() : "";
        if (!hasSupportedVideoPath(normalizedHost, path, uri.getRawQuery())) {
            throw new IllegalArgumentException(
                    "Please provide a direct YouTube or Vimeo video link (watch, shorts, embed, youtu.be, or vimeo.com/<id>)"
            );
        }
        return trimmed;
    }

    private boolean hasSupportedVideoPath(String host, String path, String rawQuery) {
        if ("youtu.be".equals(host)) {
            return YOUTU_BE_PATH_PATTERN.matcher(path).matches();
        }
        if ("youtube.com".equals(host) || "www.youtube.com".equals(host) || "m.youtube.com".equals(host)) {
            if ("/watch".equals(path)) {
                String videoId = extractQueryParam(rawQuery, "v");
                return videoId != null && YOUTUBE_ID_PATTERN.matcher(videoId).matches();
            }
            Matcher pathMatcher = YOUTUBE_PATH_ID_PATTERN.matcher(path);
            return pathMatcher.matches();
        }
        if ("vimeo.com".equals(host) || "www.vimeo.com".equals(host)) {
            return VIMEO_PATH_PATTERN.matcher(path).matches();
        }
        if ("player.vimeo.com".equals(host)) {
            return VIMEO_PLAYER_PATH_PATTERN.matcher(path).matches();
        }
        return false;
    }

    private String extractQueryParam(String rawQuery, String paramName) {
        if (rawQuery == null || rawQuery.isBlank()) {
            return null;
        }
        for (String pair : rawQuery.split("&")) {
            int eq = pair.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String key = URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8);
            if (paramName.equals(key)) {
                return URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    public String sanitizeDisplayFilename(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return "recording";
        }
        String normalized = originalFilename.replace('\\', '/');
        int lastSlash = normalized.lastIndexOf('/');
        String baseName = lastSlash >= 0 ? normalized.substring(lastSlash + 1) : normalized;
        String cleaned = baseName.replaceAll("[\\p{Cntrl}]", "").trim();
        if (cleaned.isEmpty()) {
            return "recording";
        }
        return cleaned.length() > 180 ? cleaned.substring(0, 180) : cleaned;
    }

    private ValidatedUpload validateFile(
            MultipartFile file,
            Map<String, Set<String>> allowedTypes,
            long maxBytes,
            String kindLabel,
            String allowedLabel) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please choose a " + kindLabel + " file to upload");
        }

        if (file.getSize() > maxBytes) {
            long maxMb = Math.max(1, maxBytes / (1024 * 1024));
            throw new IllegalArgumentException(
                    "File is too large. Maximum allowed " + kindLabel + " size is " + maxMb + " MB"
            );
        }

        String rawFilename = file.getOriginalFilename();
        if (rawFilename != null && rawFilename.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("Invalid filename");
        }

        String displayFilename = sanitizeDisplayFilename(rawFilename);
        String ext = extractExtension(displayFilename);

        if (EXECUTABLE_EXTENSIONS.contains(ext)) {
            throw new IllegalArgumentException("Executable or script files are not allowed");
        }

        Set<String> allowedMimes = allowedTypes.get(ext);
        if (allowedMimes == null) {
            throw new IllegalArgumentException(
                    "Unsupported " + kindLabel + " format. Allowed formats: " + allowedLabel
            );
        }

        String contentType = file.getContentType();
        if (contentType == null || contentType.isBlank()) {
            throw new IllegalArgumentException(
                    "Missing MIME type for " + ext + " " + kindLabel + " file"
            );
        }
        String baseMime = contentType.split(";")[0].trim().toLowerCase(Locale.ROOT);
        if (!allowedMimes.contains(baseMime)) {
            throw new IllegalArgumentException(
                    "Invalid MIME type '" + baseMime + "' for " + ext + " " + kindLabel + " file"
            );
        }

        byte[] header = readHeaderBytes(file);
        if (hasSuspiciousExecutableOrScriptHeader(header) || !matchesSignature(ext, header)) {
            throw new IllegalArgumentException(
                    "File content does not match the expected " + ext.toUpperCase(Locale.ROOT) + " format"
            );
        }

        String canonicalMime = CANONICAL_MIME.getOrDefault(ext, "application/octet-stream");
        return new ValidatedUpload(ext, canonicalMime, displayFilename, file.getSize());
    }

    private String extractExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot <= 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot).toLowerCase(Locale.ROOT);
    }

    private byte[] readHeaderBytes(MultipartFile file) {
        try (InputStream is = file.getInputStream()) {
            return is.readNBytes(48);
        } catch (IOException ex) {
            throw new IllegalArgumentException("Could not read uploaded file contents");
        }
    }

    private boolean hasSuspiciousExecutableOrScriptHeader(byte[] b) {
        if (b == null || b.length < 2) {
            return false;
        }
        if (b[0] == 'M' && b[1] == 'Z') {
            return true;
        }
        if (b.length >= 4 && b[0] == 0x7F && b[1] == 'E' && b[2] == 'L' && b[3] == 'F') {
            return true;
        }
        String ascii = new String(b, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
        return ascii.contains("<script")
                || ascii.contains("<!doctype")
                || ascii.contains("<html")
                || ascii.contains("<svg")
                || ascii.contains("<?php");
    }

    private boolean matchesSignature(String ext, byte[] bytes) {
        if (bytes == null || bytes.length < 3) {
            return false;
        }
        return switch (ext) {
            case ".mp3" -> isMp3(bytes);
            case ".wav" -> isRiffWithTag(bytes, "WAVE");
            case ".m4a" -> isIsoBmffWithAllowedBrand(bytes, M4A_BRANDS);
            case ".mp4" -> isIsoBmffWithAllowedBrand(bytes, MP4_BRANDS);
            case ".mov" -> isQuickTimeMov(bytes);
            case ".webm" -> isWebm(bytes);
            case ".jpg", ".jpeg" -> isJpeg(bytes);
            case ".png" -> isPng(bytes);
            case ".webp" -> isRiffWithTag(bytes, "WEBP");
            default -> false;
        };
    }

    private boolean isMp3(byte[] b) {
        boolean id3 = b.length >= 5
                && b[0] == 'I'
                && b[1] == 'D'
                && b[2] == '3'
                && (b[3] & 0xFF) < 0xFF
                && (b[4] & 0xFF) < 0xFF;
        boolean mpegSync = b.length >= 4
                && (b[0] & 0xFF) == 0xFF
                && (b[1] & 0xE0) == 0xE0
                && (b[1] & 0x18) != 0x08
                && (b[1] & 0x06) != 0x00
                && (b[2] & 0xF0) != 0xF0
                && (b[2] & 0x0C) != 0x0C;
        return id3 || mpegSync;
    }

    private boolean isRiffWithTag(byte[] b, String tag) {
        if (b.length < 12) return false;
        String riff = new String(b, 0, 4, StandardCharsets.US_ASCII);
        String type = new String(b, 8, 4, StandardCharsets.US_ASCII);
        return "RIFF".equals(riff) && tag.equals(type);
    }

    private boolean isIsoBmffWithAllowedBrand(byte[] b, Set<String> allowedBrands) {
        if (b.length < 12) return false;
        String box = new String(b, 4, 4, StandardCharsets.US_ASCII);
        if (!"ftyp".equals(box)) {
            return false;
        }
        String majorBrand = new String(b, 8, 4, StandardCharsets.US_ASCII);
        if ("qt  ".equals(majorBrand)) {
            return false;
        }
        if (allowedBrands.contains(majorBrand)) {
            return true;
        }
        // Check compatible brands if present (offset 16+ in 4-byte steps)
        for (int offset = 16; offset + 4 <= b.length; offset += 4) {
            String compat = new String(b, offset, 4, StandardCharsets.US_ASCII);
            if (allowedBrands.contains(compat)) {
                return true;
            }
        }
        return false;
    }

    private boolean isQuickTimeMov(byte[] b) {
        if (b.length < 8) return false;
        String box = new String(b, 4, 4, StandardCharsets.US_ASCII);
        if ("ftyp".equals(box)) {
            if (b.length < 12) return false;
            String majorBrand = new String(b, 8, 4, StandardCharsets.US_ASCII);
            return "qt  ".equals(majorBrand);
        }
        return QUICKTIME_CLASSIC_ATOMS.contains(box);
    }

    private boolean isWebm(byte[] b) {
        if (b.length < 4
                || (b[0] & 0xFF) != 0x1A
                || (b[1] & 0xFF) != 0x45
                || (b[2] & 0xFF) != 0xDF
                || (b[3] & 0xFF) != 0xA3) {
            return false;
        }
        String lower = new String(b, StandardCharsets.US_ASCII).toLowerCase(Locale.ROOT);
        return !(lower.contains("matroska") && !lower.contains("webm"));
    }

    private boolean isJpeg(byte[] b) {
        if (b.length < 3
                || (b[0] & 0xFF) != 0xFF
                || (b[1] & 0xFF) != 0xD8
                || (b[2] & 0xFF) != 0xFF) {
            return false;
        }
        return b.length < 4 || (b[3] & 0xFF) >= 0xC0;
    }

    private boolean isPng(byte[] b) {
        return b.length >= 8
                && (b[0] & 0xFF) == 0x89
                && b[1] == 0x50
                && b[2] == 0x4E
                && b[3] == 0x47
                && b[4] == 0x0D
                && b[5] == 0x0A
                && b[6] == 0x1A
                && b[7] == 0x0A;
    }

    public record ValidatedUpload(
            String canonicalExtension,
            String canonicalContentType,
            String displayFilename,
            long fileSize
    ) {}
}
