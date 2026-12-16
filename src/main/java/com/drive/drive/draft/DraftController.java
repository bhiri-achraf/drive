package com.drive.drive.draft;

import com.drive.drive.security.CurrentUserId;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class DraftController {

    private final DraftService draftService;

    // start the file's draft, or join the one already open
    @PostMapping("/items/{id}/draft")
    public DraftResponse open(@CurrentUserId Long userId, @PathVariable Long id) {
        return draftService.open(userId, id);
    }

    @GetMapping("/items/{id}/draft")
    public DraftResponse current(@CurrentUserId Long userId, @PathVariable Long id) {
        return draftService.current(userId, id);
    }

    @PutMapping("/drafts/{draftId}")
    public DraftResponse save(@CurrentUserId Long userId, @PathVariable Long draftId,
                              @Valid @RequestBody SaveDraftRequest request) {
        return draftService.save(userId, draftId, request);
    }

    @PostMapping("/drafts/{draftId}/publish")
    public DraftResponse publish(@CurrentUserId Long userId, @PathVariable Long draftId,
                                 @Valid @RequestBody(required = false) PublishDraftRequest request) {
        return draftService.publish(userId, draftId, request);
    }

    @DeleteMapping("/drafts/{draftId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void discard(@CurrentUserId Long userId, @PathVariable Long draftId) {
        draftService.discard(userId, draftId);
    }
}
