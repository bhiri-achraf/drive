package com.drive.drive.file;

import com.drive.drive.common.web.PageResponse;
import com.drive.drive.item.ItemResponse;
import com.drive.drive.security.CurrentUserId;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    // multipart/form-data: a "file" part, and an optional parentId (no parentId = root of my drive)
    @PostMapping(value = "/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ItemResponse upload(@CurrentUserId Long userId,
                               @RequestParam(required = false) Long parentId,
                               @RequestPart("file") MultipartFile file) {
        return fileService.upload(userId, parentId, file);
    }

    @GetMapping("/items/{id}/content")
    public ResponseEntity<InputStreamResource> download(@CurrentUserId Long userId, @PathVariable Long id,
                                                        @RequestParam(required = false) Long versionId) {
        return asResponse(fileService.download(userId, id, versionId));
    }

    @PostMapping(value = "/items/{id}/versions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public VersionResponse addVersion(@CurrentUserId Long userId, @PathVariable Long id,
                                      @RequestPart("file") MultipartFile file,
                                      @RequestParam(required = false) String changeNote) {
        return fileService.addVersion(userId, id, file, changeNote);
    }

    @GetMapping("/items/{id}/versions")
    public PageResponse<VersionResponse> versions(@CurrentUserId Long userId, @PathVariable Long id,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        return fileService.listVersions(userId, id, page, size);
    }

    @PostMapping("/items/{id}/versions/{versionId}/restore")
    public VersionResponse restore(@CurrentUserId Long userId, @PathVariable Long id, @PathVariable Long versionId) {
        return fileService.restoreVersion(userId, id, versionId);
    }

    // shared with the public share-link download
    public static ResponseEntity<InputStreamResource> asResponse(DownloadedFile file) {
        // filename*=UTF-8''... keeps accents and spaces correct in every browser
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(file.name(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(file.mimeType()))
                .contentLength(file.sizeBytes())
                .body(new InputStreamResource(file.content()));
    }
}
