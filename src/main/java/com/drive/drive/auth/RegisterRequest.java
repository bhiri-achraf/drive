package com.drive.drive.auth;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.nio.charset.StandardCharsets;

// only what a stranger may choose: no role, no quota, no "active".
// The server decides those, with the defaults in UserEntity.
public record RegisterRequest(
        @NotBlank @Size(max = 255) @Email String email,
        @NotBlank @Size(max = 150) String fullName,
        @Size(max = 500) String avatarUrl,
        @NotBlank @Size(min = 8, message = "must have at least 8 characters") String password
) {
    // BCrypt accepts 72 bytes maximum (a letter like "é" is 2 bytes)
    @AssertTrue(message = "password is too long")
    public boolean isPasswordShortEnough() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
