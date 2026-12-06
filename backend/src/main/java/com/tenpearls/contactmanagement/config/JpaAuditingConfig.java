package com.tenpearls.contactmanagement.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Turns on automatic created/updated timestamps for entities extending Auditable.
 * Kept out of the main application class so web-layer test slices don't need JPA.
 */
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {
}
