package com.pulseops.shared.config;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.mock.env.MockEnvironment;

class StartupEnvironmentValidatorTests {

    @Test
    void productionRejectsMissingDatabasePassword() {
        MockEnvironment environment = productionEnvironment();
        environment.setProperty("DB_PASSWORD", "");

        assertThatThrownBy(() -> validator(environment, true).run(new DefaultApplicationArguments(new String[0])))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("DB_PASSWORD");
    }

    @Test
    void productionRejectsPlaceholderDatabasePassword() {
        MockEnvironment environment = productionEnvironment();
        environment.setProperty("DB_PASSWORD", "CHANGE_ME_DB_PASSWORD");

        assertThatThrownBy(() -> validator(environment, true).run(new DefaultApplicationArguments(new String[0])))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("DB_PASSWORD");
    }

    @Test
    void productionRequiresSecureRefreshCookie() {
        MockEnvironment environment = productionEnvironment();

        assertThatThrownBy(() -> validator(environment, false).run(new DefaultApplicationArguments(new String[0])))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("PULSEOPS_COOKIE_SECURE=true");
    }

    @Test
    void productionStartsWhenRequiredSecretsAndCookieSecurityAreConfigured() {
        MockEnvironment environment = productionEnvironment();

        assertThatCode(() -> validator(environment, true).run(new DefaultApplicationArguments(new String[0])))
            .doesNotThrowAnyException();
    }

    private MockEnvironment productionEnvironment() {
        return new MockEnvironment()
            .withProperty("DB_PASSWORD", "configured-db-password");
    }

    private StartupEnvironmentValidator validator(MockEnvironment environment, boolean secureCookie) {
        PulseOpsProperties properties = new PulseOpsProperties();
        properties.getAuth().setJwtSecret("A".repeat(48));
        properties.getAuth().setCookieSecure(secureCookie);
        environment.setActiveProfiles("prod");
        return new StartupEnvironmentValidator(environment, properties);
    }
}
