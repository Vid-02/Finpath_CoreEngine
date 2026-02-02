package com.finpath.core;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * FinPath Core Engine
 * 
 * Secure backend for financial guidance platform serving students and immigrants.
 * 
 * Features:
 * - User profile management with encrypted PII
 * - Visa status tracking for legal compliance guidance
 * - Financial goals and progress tracking
 * - Full audit logging for compliance
 * - Event-driven architecture via Kafka
 * - Redis caching for performance
 * - Auth0 integration for secure authentication
 * 
 * @author FinPath Team
 * @version 1.0.0
 */
@SpringBootApplication
@EnableJpaAuditing
@EnableCaching
@EnableAsync
public class FinPathCoreApplication {

    public static void main(String[] args) {
        SpringApplication.run(FinPathCoreApplication.class, args);
    }
}
