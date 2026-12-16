package com.drive.drive.comment;

import com.drive.drive.common.web.PageResponse;
import com.drive.drive.security.CurrentUserId;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @GetMapping("/items/{id}/comments")
    public PageResponse<CommentResponse> list(@CurrentUserId Long userId, @PathVariable Long id,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "50") int size) {
        return commentService.list(userId, id, page, size);
    }

    @PostMapping("/items/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse add(@CurrentUserId Long userId, @PathVariable Long id,
                               @Valid @RequestBody CommentRequest request) {
        return commentService.add(userId, id, request);
    }

    @PatchMapping("/comments/{commentId}")
    public CommentResponse edit(@CurrentUserId Long userId, @PathVariable Long commentId,
                                @Valid @RequestBody EditCommentRequest request) {
        return commentService.edit(userId, commentId, request);
    }

    @DeleteMapping("/comments/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUserId Long userId, @PathVariable Long commentId) {
        commentService.delete(userId, commentId);
    }

    @PostMapping("/comments/{commentId}/resolve")
    public CommentResponse resolve(@CurrentUserId Long userId, @PathVariable Long commentId) {
        return commentService.resolve(userId, commentId, true);
    }

    @PostMapping("/comments/{commentId}/reopen")
    public CommentResponse reopen(@CurrentUserId Long userId, @PathVariable Long commentId) {
        return commentService.resolve(userId, commentId, false);
    }
}
