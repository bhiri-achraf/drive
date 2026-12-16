package com.drive.drive.comment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// parentId: set to answer an existing comment (a reply), null for a new thread
public record CommentRequest(@NotBlank @Size(max = 10_000) String body, Long parentId) {
}
