package com.drive.drive.comment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EditCommentRequest(@NotBlank @Size(max = 10_000) String body) {
}
