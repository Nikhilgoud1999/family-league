package com.familyleague.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Kept separate from the main application class so @WebMvcTest slices
 * do not pull in JPA auditing and fail with "JPA metamodel must not be empty".
 */
@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditAwareImpl")
public class JpaConfig {
}
