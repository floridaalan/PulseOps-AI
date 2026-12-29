package com.pulseops.shared.config;

import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Logs active integration flags at startup and fails fast in production
 * if required security configuration is missing or left as a placeholder.
 */
@Component
public class StartupEnvironmentValidator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupEnvironmentValidator.class);

    private final Environment environment;
    private final PulseOpsProperties properties;

    public StartupEnvironmentValidator(Environment environment, PulseOpsProperties properties) {
        this.environment = environment;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        boolean isProd = Arrays.asList(environment.getActiveProfiles()).contains("prod");
        String jwtSecret = properties.getAuth().getJwtSecret();

        if (isProd) {
            if (jwtSecret == null || jwtSecret.isBlank() || jwtSecret.startsWith("CHANGE_ME") || jwtSecret.length() < 32) {
                throw new IllegalStateException("Production profile requires a valid JWT_SECRET (minimum 32 characters).");
            }
            String databasePassword = environment.getProperty("DB_PASSWORD");
            if (databasePassword == null || databasePassword.isBlank() || databasePassword.startsWith("CHANGE_ME")) {
                throw new IllegalStateException("Production profile requires a non-placeholder DB_PASSWORD.");
            }
            if (!properties.getAuth().isCookieSecure()) {
                throw new IllegalStateException("Production profile requires PULSEOPS_COOKIE_SECURE=true.");
            }
            if (properties.getDemo().isEnabled()) {
                log.warn("PulseOps AI started in PROD profile with Demo Mode ENABLED. Disable PULSEOPS_DEMO_ENABLED for live workloads.");
            }
        }

        log.info(
            "PulseOps AI initialized | profiles={} | demoMode={} | registrationEnabled={} | prometheus={} | loki={} | ai={}",
            Arrays.toString(environment.getActiveProfiles()),
            properties.getDemo().isEnabled(),
            properties.getAuth().isRegistrationEnabled(),
            properties.getIntegrations().getPrometheus().isEnabled(),
            properties.getIntegrations().getLoki().isEnabled(),
            properties.getIntegrations().getAi().isEnabled()
        );
    }
}
