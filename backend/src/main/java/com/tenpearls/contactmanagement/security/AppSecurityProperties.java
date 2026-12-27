package com.tenpearls.contactmanagement.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

/** {@code app.security.*} settings; the app refuses to start if they are invalid. */
@Validated
@ConfigurationProperties("app.security")
public record AppSecurityProperties(
        // HS256 needs a key of at least 256 bits
        @NotBlank @Size(min = 32) String jwtSecret,
        @NotNull @DurationMin(seconds = 1) Duration jwtExpiration,
        @NotEmpty List<String> corsAllowedOrigins) {
}
