package com.drive.drive.sharelink;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Size;

import java.time.Instant;

// both optional: no password = anyone with the link, no expiresAt = until revoked
public record ShareLinkRequest(@Size(min = 4, max = 72) String password, @Future Instant expiresAt) {
}
