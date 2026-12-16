package com.drive.drive.sharelink;

import com.drive.drive.common.web.PageResponse;
import com.drive.drive.file.FileController;
import com.drive.drive.item.ItemResponse;
import com.drive.drive.security.CurrentUserId;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ShareLinkController {

    private static final String PASSWORD_HEADER = "X-Link-Password";

    private final ShareLinkService shareLinkService;

    // ---- the owner (logged in) ----

    @PostMapping("/items/{id}/links")
    @ResponseStatus(HttpStatus.CREATED)
    public ShareLinkResponse create(@CurrentUserId Long userId, @PathVariable Long id,
                                    @Valid @RequestBody ShareLinkRequest request) {
        return shareLinkService.create(userId, id, request);
    }

    @GetMapping("/items/{id}/links")
    public List<ShareLinkResponse> list(@CurrentUserId Long userId, @PathVariable Long id) {
        return shareLinkService.list(userId, id);
    }

    @DeleteMapping("/items/{id}/links/{linkId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@CurrentUserId Long userId, @PathVariable Long id, @PathVariable Long linkId) {
        shareLinkService.revoke(userId, id, linkId);
    }

    // ---- public: no token needed (SecurityConfig opens /api/public/**).
    // The password goes in a header, not the URL, so it doesn't end up in logs and browser history ----

    @GetMapping("/public/links/{token}")
    public ItemResponse open(@PathVariable String token,
                             @RequestHeader(name = PASSWORD_HEADER, required = false) String password) {
        return shareLinkService.open(token, password);
    }

    @GetMapping("/public/links/{token}/items")
    public PageResponse<ItemResponse> list(@PathVariable String token,
                                           @RequestHeader(name = PASSWORD_HEADER, required = false) String password,
                                           @RequestParam(required = false) Long parentId,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return shareLinkService.list(token, password, parentId, page, size);
    }

    @GetMapping("/public/links/{token}/content")
    public ResponseEntity<InputStreamResource> download(@PathVariable String token,
                                                        @RequestHeader(name = PASSWORD_HEADER, required = false) String password,
                                                        @RequestParam(required = false) Long itemId) {
        return FileController.asResponse(shareLinkService.download(token, password, itemId));
    }
}
