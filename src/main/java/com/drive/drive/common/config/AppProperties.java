package com.drive.drive.common.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.convert.DurationUnit;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.time.temporal.ChronoUnit;

/**
 * Every "app.*" setting of application.properties, in one typed object.
 * A missing or wrong value stops the app at startup, with the name of the setting,
 * instead of failing later in the middle of a request.
 *
 * The units stay the ones written in application.properties: app.jwt.access-token-minutes=15 is 15 minutes.
 */
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @Valid @NotNull Jwt jwt,
        @NotNull @DurationUnit(ChronoUnit.DAYS) Duration refreshTokenDays,
        @NotNull @DurationUnit(ChronoUnit.DAYS) Duration invitationDays,
        @Valid @NotNull Storage storage,
        @Valid @NotNull Extraction extraction,
        // false on the public demo server: nobody can create an account there
        boolean registrationOpen,
        @Valid @NotNull Demo demo
) {

    public record Demo(
            // creates the read-only demo account (demo@demo.com) and fills its drive from seedDir
            boolean enabled,
            // a folder on disk: its sub-folders become drive folders, its files are uploaded
            @NotBlank String seedDir
    ) {
    }

    public record Jwt(
            // base64 of at least 32 bytes (HS256), comes from JWT_SECRET in .env
            @NotBlank String secret,
            @NotNull @DurationUnit(ChronoUnit.MINUTES) Duration accessTokenMinutes
    ) {
    }

    public record Storage(
            // the folder where the bytes of the files are written
            @NotBlank String root
    ) {
    }

    public record Extraction(
            // read by @Scheduled in ExtractionWorker: how often it looks for work
            @NotNull @DurationUnit(ChronoUnit.MILLIS) Duration pollMs,
            @NotBlank String tesseractCommand
    ) {
    }
}
