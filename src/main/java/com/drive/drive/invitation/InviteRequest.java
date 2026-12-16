package com.drive.drive.invitation;

import com.drive.drive.permission.AccessRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record InviteRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotNull AccessRole role
) {
}
