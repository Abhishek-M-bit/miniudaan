package com.udaan.udaan_backend.controller;

import com.udaan.udaan_backend.entity.MediaType;
import com.udaan.udaan_backend.service.TalentPortfolioService;
import com.udaan.udaan_backend.service.TalentPortfolioService.LoadedMediaResource;
import com.udaan.udaan_backend.service.TalentPortfolioService.MediaStreamInfo;
import com.udaan.udaan_backend.service.TalentPortfolioService.PortfolioMediaResponse;
import com.udaan.udaan_backend.service.TalentPortfolioService.PrivatePortfolioResponse;
import com.udaan.udaan_backend.service.TalentPortfolioService.PublicPortfolioResponse;
import com.udaan.udaan_backend.service.TalentPortfolioService.UpdatePortfolioCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRange;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

@RestController
@RequestMapping("/api/talents")
public class TalentPortfolioController {

    private static final long MAX_CHUNK_SIZE = 1024 * 1024; // 1 MB chunk for range requests

    private final TalentPortfolioService portfolioService;

    public TalentPortfolioController(TalentPortfolioService portfolioService) {
        this.portfolioService = portfolioService;
    }

    @GetMapping("/{id}/portfolio")
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<PrivatePortfolioResponse> getPrivatePortfolio(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(
                portfolioService.getPrivatePortfolio(id, authentication.getName())
        );
    }

    @PutMapping("/{id}/portfolio")
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<PrivatePortfolioResponse> updatePortfolio(
            @PathVariable Long id,
            @Valid @RequestBody UpdatePortfolioRequest request,
            Authentication authentication) {
        UpdatePortfolioCommand command = new UpdatePortfolioCommand(
                request.talentName(),
                request.category(),
                request.description(),
                request.city(),
                request.headline(),
                request.about(),
                request.genres(),
                request.languages(),
                request.vocalStyle(),
                request.experienceLevel(),
                request.experienceSummary(),
                request.achievement(),
                request.availability(),
                request.portfolioPublic()
        );
        return ResponseEntity.ok(
                portfolioService.updatePortfolio(id, authentication.getName(), command)
        );
    }

    @PutMapping("/{id}/portfolio/visibility")
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<PrivatePortfolioResponse> updateVisibility(
            @PathVariable Long id,
            @Valid @RequestBody VisibilityRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(
                portfolioService.updateVisibility(id, authentication.getName(), request.portfolioPublic())
        );
    }

    @GetMapping("/{id}/portfolio/public")
    public ResponseEntity<PublicPortfolioResponse> getPublicPortfolio(
            @PathVariable Long id,
            Authentication authentication) {
        String requester = authentication != null ? authentication.getName() : null;
        return ResponseEntity.ok(portfolioService.getPublicPortfolio(id, requester));
    }

    @PostMapping(value = "/{id}/portfolio/photo", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<PrivatePortfolioResponse> uploadPhoto(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            Authentication authentication) {
        return ResponseEntity.ok(
                portfolioService.uploadProfilePhoto(id, authentication.getName(), file)
        );
    }

    @DeleteMapping("/{id}/portfolio/photo")
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<PrivatePortfolioResponse> deletePhoto(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(
                portfolioService.deleteProfilePhoto(id, authentication.getName())
        );
    }

    @GetMapping("/{id}/portfolio/photo")
    public ResponseEntity<Resource> getPhoto(
            @PathVariable Long id,
            Authentication authentication) {
        String requester = authentication != null ? authentication.getName() : null;
        LoadedMediaResource loaded = portfolioService.loadProfilePhoto(id, requester);
        org.springframework.http.MediaType mediaType = MediaTypeFactory
                .getMediaType(loaded.filename())
                .orElse(org.springframework.http.MediaType.parseMediaType(loaded.contentType()));

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.noCache())
                .body(loaded.resource());
    }

    @GetMapping("/{id}/portfolio/media")
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<List<PortfolioMediaResponse>> getOwnedMedia(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(
                portfolioService.getOwnedMedia(id, authentication.getName())
        );
    }

    @PostMapping(value = "/{id}/portfolio/media", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<PortfolioMediaResponse> uploadMedia(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @RequestParam("mediaType") MediaType mediaType,
            @RequestParam("title") String title,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "featured", defaultValue = "false") boolean featured,
            @RequestParam(value = "durationSeconds", required = false) Integer durationSeconds,
            Authentication authentication) {
        PortfolioMediaResponse created = portfolioService.uploadMedia(
                id,
                authentication.getName(),
                file,
                mediaType,
                title,
                description,
                featured,
                durationSeconds
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/{id}/portfolio/media/external")
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<PortfolioMediaResponse> addExternalVideo(
            @PathVariable Long id,
            @Valid @RequestBody ExternalVideoRequest request,
            Authentication authentication) {
        PortfolioMediaResponse created = portfolioService.addExternalVideo(
                id,
                authentication.getName(),
                request.title(),
                request.description(),
                request.externalUrl(),
                Boolean.TRUE.equals(request.featured())
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}/portfolio/media/{mediaId}")
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<PortfolioMediaResponse> updateMedia(
            @PathVariable Long id,
            @PathVariable Long mediaId,
            @Valid @RequestBody UpdateMediaRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(
                portfolioService.updateMedia(
                        id,
                        mediaId,
                        authentication.getName(),
                        request.title(),
                        request.description(),
                        request.featured(),
                        request.displayOrder()
                )
        );
    }

    @PutMapping("/{id}/portfolio/media/{mediaId}/featured")
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<PortfolioMediaResponse> setFeaturedMedia(
            @PathVariable Long id,
            @PathVariable Long mediaId,
            @RequestBody(required = false) FeaturedRequest request,
            Authentication authentication) {
        boolean featured = request == null || request.featured() == null || request.featured();
        return ResponseEntity.ok(
                portfolioService.setFeaturedMedia(id, mediaId, authentication.getName(), featured)
        );
    }

    @PutMapping("/{id}/portfolio/media/reorder")
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<List<PortfolioMediaResponse>> reorderMedia(
            @PathVariable Long id,
            @Valid @RequestBody ReorderMediaRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(
                portfolioService.reorderMedia(id, authentication.getName(), request.mediaIds())
        );
    }

    @DeleteMapping("/{id}/portfolio/media/{mediaId}")
    @PreAuthorize("hasRole('SINGER')")
    public ResponseEntity<Void> deleteMedia(
            @PathVariable Long id,
            @PathVariable Long mediaId,
            Authentication authentication) {
        portfolioService.deleteMedia(id, mediaId, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/portfolio/media/{mediaId}/stream")
    public ResponseEntity<?> streamMedia(
            @PathVariable Long id,
            @PathVariable Long mediaId,
            @RequestHeader HttpHeaders headers,
            Authentication authentication) throws IOException {
        String requester = authentication != null ? authentication.getName() : null;
        String rawRangeHeader = headers.getFirst(HttpHeaders.RANGE);

        if (rawRangeHeader != null && !rawRangeHeader.isBlank()) {
            MediaStreamInfo info = portfolioService.getMediaStreamInfo(id, mediaId, requester);
            LoadedMediaResource fullFallback = null;
            long contentLength;
            org.springframework.http.MediaType mediaType;
            if (info != null) {
                contentLength = info.contentLength();
                mediaType = org.springframework.http.MediaType.parseMediaType(info.contentType());
            } else {
                fullFallback = portfolioService.loadMediaStream(id, mediaId, requester);
                contentLength = fullFallback.resource().contentLength();
                mediaType = org.springframework.http.MediaType.parseMediaType(fullFallback.contentType());
            }

            if (contentLength <= 0) {
                return rangeNotSatisfiable(contentLength);
            }
            final List<HttpRange> ranges;
            try {
                ranges = headers.getRange();
            } catch (IllegalArgumentException ex) {
                return rangeNotSatisfiable(contentLength);
            }
            if (ranges == null || ranges.isEmpty()) {
                return rangeNotSatisfiable(contentLength);
            }
            HttpRange range = ranges.get(0);
            long start = range.getRangeStart(contentLength);
            long end = range.getRangeEnd(contentLength);
            if (start < 0 || start >= contentLength || end < start) {
                return rangeNotSatisfiable(contentLength);
            }
            long rangeLength = Math.min(MAX_CHUNK_SIZE, end - start + 1);
            long requestedEnd = start + rangeLength - 1;

            byte[] chunk;
            LoadedMediaResource ranged = info != null
                    ? portfolioService.loadMediaStreamRange(id, mediaId, requester, start, requestedEnd)
                    : null;
            if (ranged != null) {
                try (InputStream in = ranged.resource().getInputStream()) {
                    chunk = in.readNBytes((int) rangeLength);
                }
            } else {
                LoadedMediaResource fallbackSource = fullFallback != null
                        ? fullFallback
                        : portfolioService.loadMediaStream(id, mediaId, requester);
                try (InputStream in = fallbackSource.resource().getInputStream()) {
                    in.skipNBytes(start);
                    chunk = in.readNBytes((int) rangeLength);
                }
            }

            if (chunk.length == 0) {
                return rangeNotSatisfiable(contentLength);
            }
            long actualEnd = start + chunk.length - 1;
            return ResponseEntity.status(HttpStatus.PARTIAL_CONTENT)
                    .contentType(mediaType)
                    .contentLength(chunk.length)
                    .header(HttpHeaders.CONTENT_RANGE, "bytes " + start + "-" + actualEnd + "/" + contentLength)
                    .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                    .header("X-Content-Type-Options", "nosniff")
                    .cacheControl(CacheControl.noStore())
                    .body(chunk);
        }

        LoadedMediaResource loaded = portfolioService.loadMediaStream(id, mediaId, requester);
        org.springframework.http.MediaType mediaType = org.springframework.http.MediaType.parseMediaType(
                loaded.contentType()
        );
        long contentLength = loaded.resource().contentLength();

        return ResponseEntity.ok()
                .contentType(mediaType)
                .contentLength(contentLength)
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.noStore())
                .body(loaded.resource());
    }

    private ResponseEntity<Void> rangeNotSatisfiable(long contentLength) {
        return ResponseEntity.status(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE)
                .header(HttpHeaders.CONTENT_RANGE, "bytes */" + Math.max(0L, contentLength))
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .header("X-Content-Type-Options", "nosniff")
                .build();
    }

    public record UpdatePortfolioRequest(
            String talentName,
            String category,
            @Size(max = 1000, message = "Description must be at most 1000 characters")
            String description,
            @Size(max = 120, message = "City must be at most 120 characters")
            String city,
            @Size(max = 300, message = "Introduction must be at most 300 characters")
            String headline,
            @Size(max = 3000, message = "About section must be at most 3000 characters")
            String about,
            @Size(max = 500, message = "Genres must be at most 500 characters")
            String genres,
            @Size(max = 500, message = "Languages must be at most 500 characters")
            String languages,
            @Size(max = 255, message = "Vocal style must be at most 255 characters")
            String vocalStyle,
            String experienceLevel,
            @Size(max = 2000, message = "Experience history must be at most 2000 characters")
            String experienceSummary,
            @Size(max = 500, message = "Achievements must be at most 500 characters")
            String achievement,
            String availability,
            Boolean portfolioPublic
    ) {}

    public record VisibilityRequest(@NotNull(message = "Visibility flag is required") Boolean portfolioPublic) {}

    public record ExternalVideoRequest(
            @NotBlank(message = "Video title is required")
            @Size(max = 200, message = "Title must be at most 200 characters")
            String title,
            @Size(max = 1000, message = "Description must be at most 1000 characters")
            String description,
            @NotBlank(message = "External video URL is required")
            @Size(max = 500, message = "URL must be at most 500 characters")
            String externalUrl,
            Boolean featured
    ) {}

    public record UpdateMediaRequest(
            @NotBlank(message = "Title is required")
            @Size(max = 200, message = "Title must be at most 200 characters")
            String title,
            @Size(max = 1000, message = "Description must be at most 1000 characters")
            String description,
            Boolean featured,
            Integer displayOrder
    ) {}

    public record FeaturedRequest(Boolean featured) {}

    public record ReorderMediaRequest(@NotNull(message = "Media IDs are required") List<Long> mediaIds) {}
}
