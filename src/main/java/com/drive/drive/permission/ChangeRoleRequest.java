package com.drive.drive.permission;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

// expiresAt null = no end date
public record ChangeRoleRequest(@NotNull AccessRole role, @Future Instant expiresAt) {
}
