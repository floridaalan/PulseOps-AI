package com.pulseops.shared.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed installation configuration properties for PulseOps AI.
 * Secrets are supplied solely via environment variables.
 */
@ConfigurationProperties(prefix = "pulseops")
public class PulseOpsProperties {

    private final Demo demo = new Demo();
    private final Auth auth = new Auth();
    private final Bootstrap bootstrap = new Bootstrap();
    private final Cors cors = new Cors();
    private final Integrations integrations = new Integrations();
    private int retentionDays = 30;

    public Demo getDemo() {
        return demo;
    }

    public Auth getAuth() {
        return auth;
    }

    public Bootstrap getBootstrap() {
        return bootstrap;
    }

    public Cors getCors() {
        return cors;
    }

    public Integrations getIntegrations() {
        return integrations;
    }

    public int getRetentionDays() {
        return retentionDays;
    }

    public void setRetentionDays(int retentionDays) {
        this.retentionDays = retentionDays;
    }

    public static class Demo {
        private boolean enabled = false;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }

    public static class Auth {
        private boolean registrationEnabled = false;
        private boolean cookieSecure = true;
        private String jwtSecret = "";
        private long accessTtlSeconds = 900;
        private long refreshTtlSeconds = 604800;

        public boolean isRegistrationEnabled() {
            return registrationEnabled;
        }

        public void setRegistrationEnabled(boolean registrationEnabled) {
            this.registrationEnabled = registrationEnabled;
        }

        public boolean isCookieSecure() {
            return cookieSecure;
        }

        public void setCookieSecure(boolean cookieSecure) {
            this.cookieSecure = cookieSecure;
        }

        public String getJwtSecret() {
            return jwtSecret;
        }

        public void setJwtSecret(String jwtSecret) {
            this.jwtSecret = jwtSecret;
        }

        public long getAccessTtlSeconds() {
            return accessTtlSeconds;
        }

        public void setAccessTtlSeconds(long accessTtlSeconds) {
            this.accessTtlSeconds = accessTtlSeconds;
        }

        public long getRefreshTtlSeconds() {
            return refreshTtlSeconds;
        }

        public void setRefreshTtlSeconds(long refreshTtlSeconds) {
            this.refreshTtlSeconds = refreshTtlSeconds;
        }
    }

    public static class Bootstrap {
        private String adminEmail = "";
        private String adminPassword = "";

        public String getAdminEmail() {
            return adminEmail;
        }

        public void setAdminEmail(String adminEmail) {
            this.adminEmail = adminEmail;
        }

        public String getAdminPassword() {
            return adminPassword;
        }

        public void setAdminPassword(String adminPassword) {
            this.adminPassword = adminPassword;
        }
    }

    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:5173");

        public List<String> getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(List<String> allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }
    }

    public static class Integrations {
        private final EndpointConfig prometheus = new EndpointConfig();
        private final EndpointConfig loki = new EndpointConfig();
        private final AiConfig ai = new AiConfig();

        public EndpointConfig getPrometheus() {
            return prometheus;
        }

        public EndpointConfig getLoki() {
            return loki;
        }

        public AiConfig getAi() {
            return ai;
        }
    }

    public static class EndpointConfig {
        private boolean enabled = false;
        private String baseUrl = "";
        private int timeoutMs = 3000;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public int getTimeoutMs() {
            return timeoutMs;
        }

        public void setTimeoutMs(int timeoutMs) {
            this.timeoutMs = timeoutMs;
        }
    }

    public static class AiConfig {
        private boolean enabled = false;
        private String provider = "openai";
        private String baseUrl = "";
        private String model = "gpt-4o-mini";
        private int timeoutMs = 15000;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getProvider() {
            return provider;
        }

        public void setProvider(String provider) {
            this.provider = provider;
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }

        public int getTimeoutMs() {
            return timeoutMs;
        }

        public void setTimeoutMs(int timeoutMs) {
            this.timeoutMs = timeoutMs;
        }
    }
}
