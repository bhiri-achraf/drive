package com.drive.drive.draft;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// lockVersion: the version of the draft I loaded. If someone saved since, mine is out of date -> 409
public record SaveDraftRequest(@NotNull @Size(max = 1_000_000) String content, @NotNull Integer lockVersion) {
}
