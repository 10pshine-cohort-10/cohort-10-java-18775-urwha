package com.tenpearls.contactmanagement.security;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class AppSecurityPropertiesTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class))
            .withUserConfiguration(PropertiesConfig.class)
            .withPropertyValues(
                    "app.security.jwt-secret=test-only-secret-key-at-least-32-characters-long",
                    "app.security.cors-allowed-origins=http://localhost:5173");

    @Test
    void positiveExpirationIsAccepted() {
        runner.withPropertyValues("app.security.jwt-expiration=24h")
                .run(context -> assertThat(context.getBean(AppSecurityProperties.class).jwtExpiration())
                        .isEqualTo(Duration.ofHours(24)));
    }

    @Test
    void zeroOrNegativeExpirationStopsStartup() {
        runner.withPropertyValues("app.security.jwt-expiration=0s")
                .run(context -> assertThat(context).hasFailed());
        runner.withPropertyValues("app.security.jwt-expiration=-1h")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void shortSecretStopsStartup() {
        runner.withPropertyValues("app.security.jwt-expiration=24h", "app.security.jwt-secret=change-me")
                .run(context -> assertThat(context).hasFailed());
    }

    @Configuration
    @EnableConfigurationProperties(AppSecurityProperties.class)
    static class PropertiesConfig {
    }
}
