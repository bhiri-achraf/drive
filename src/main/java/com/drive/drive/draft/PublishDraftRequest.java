package com.drive.drive.draft;

import jakarta.validation.constraints.Size;

public record PublishDraftRequest(@Size(max = 500) String changeNote) {
}
