package com.pulseops;

import org.springframework.boot.SpringApplication;

/**
 * Convenience test-classpath launcher for running PulseOps AI locally with the
 * 'test' profile (in-memory H2 MySQL compatibility mode) via `mvn spring-boot:test-run`.
 */
public final class TestPulseOpsApplication {

    private TestPulseOpsApplication() {
    }

    public static void main(String[] args) {
        SpringApplication.from(PulseOpsApplication::main)
            .withAdditionalProfiles("test")
            .run(args);
    }
}
