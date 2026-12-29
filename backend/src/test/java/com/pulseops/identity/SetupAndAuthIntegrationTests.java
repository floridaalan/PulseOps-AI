package com.pulseops.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pulseops.identity.domain.Role;
import com.pulseops.identity.domain.User;
import com.pulseops.identity.dto.SetupAdminRequest;
import com.pulseops.identity.repository.RefreshTokenRepository;
import com.pulseops.identity.repository.UserRepository;
import com.pulseops.identity.service.AuthService;
import com.pulseops.identity.service.AuthSessionService;
import com.pulseops.identity.service.SetupService;
import com.pulseops.shared.exception.ConflictException;
import com.pulseops.shared.exception.UnauthorizedException;
import com.pulseops.workspace.domain.WorkspaceSettings;
import com.pulseops.workspace.repository.WorkspaceSettingsRepository;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SetupAndAuthIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private WorkspaceSettingsRepository workspaceRepository;

    @Autowired
    private SetupService setupService;

    @Autowired
    private AuthService authService;

    @BeforeEach
    void resetDatabaseState() {
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
        WorkspaceSettings settings = workspaceRepository.findById(WorkspaceSettingsRepository.SINGLETON_ID)
            .orElseThrow();
        settings.setName("PulseOps AI");
        settings.setEnvironmentLabel("Production");
        settings.setRegionLabel("prod · us-east-1");
        settings.setSetupCompleted(false);
        settings.setSetupCompletedAt(null);
        settings.setRegistrationEnabled(false);
        settings.setUpdatedAt(Instant.now());
        workspaceRepository.save(settings);
    }

    @Test
    void setupAdminInitializesOnceAndLocksSubsequentAttempts() throws Exception {
        mockMvc.perform(get("/api/v1/system/status"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.setupRequired").value(true))
            .andExpect(jsonPath("$.registrationEnabled").value(false));

        String setupBody = """
            {
              "fullName": "Elena Vance",
              "email": "Elena.Vance@acme-cloud.io",
              "password": "StrongAdminPassword!123",
              "workspaceName": "Acme Cloud SRE",
              "environmentLabel": "Production",
              "regionLabel": "prod · us-east-1"
            }
            """;

        MvcResult result = mockMvc.perform(post("/api/v1/setup/admin")
                .contentType(MediaType.APPLICATION_JSON)
                .content(setupBody))
            .andExpect(status().isCreated())
            .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString(AuthSessionService.REFRESH_COOKIE_NAME + "=")))
            .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.user.email").value("elena.vance@acme-cloud.io"))
            .andExpect(jsonPath("$.user.role").value("ADMIN"))
            .andExpect(jsonPath("$.user.avatarInitials").value("EV"))
            .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
            .andExpect(jsonPath("$.workspace.name").value("Acme Cloud SRE"))
            .andExpect(jsonPath("$.workspace.setupCompleted").value(true))
            .andReturn();

        User persisted = userRepository.findByEmailIgnoreCase("elena.vance@acme-cloud.io").orElseThrow();
        assertThat(persisted.getPasswordHash()).startsWith("$2a$").isNotEqualTo("StrongAdminPassword!123");

        mockMvc.perform(get("/api/v1/system/status"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.setupRequired").value(false))
            .andExpect(jsonPath("$.workspace.name").value("Acme Cloud SRE"));

        mockMvc.perform(post("/api/v1/setup/admin")
                .contentType(MediaType.APPLICATION_JSON)
                .content(setupBody))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.title").value("Operation Conflict"));

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        String token = json.get("accessToken").asText();

        mockMvc.perform(get("/api/v1/auth/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.email").value("elena.vance@acme-cloud.io"));
    }

    @Test
    void rejectsWeakPasswordDuringSetup() throws Exception {
        String invalidBody = """
            {
              "fullName": "Elena Vance",
              "email": "elena@acme-cloud.io",
              "password": "short"
            }
            """;

        mockMvc.perform(post("/api/v1/setup/admin")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidBody))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.password").isNotEmpty());
    }

    @Test
    void concurrentFirstAdminSetupAllowsExactlyOneSuccess() throws Exception {
        int threads = 2;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);

        List<Callable<Boolean>> tasks = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            final int idx = i;
            tasks.add(() -> {
                ready.countDown();
                start.await();
                try {
                    setupService.initializeFirstAdmin(new SetupAdminRequest(
                        "Admin " + idx,
                        "admin" + idx + "@pulseops.io",
                        "StrongPassword!1234",
                        "PulseOps",
                        "Production",
                        "us-east-1"
                    ));
                    return true;
                } catch (ConflictException ex) {
                    return false;
                }
            });
        }

        List<Future<Boolean>> futures = new ArrayList<>();
        for (Callable<Boolean> task : tasks) {
            futures.add(executor.submit(task));
        }
        ready.await();
        start.countDown();

        int successes = 0;
        for (Future<Boolean> future : futures) {
            if (Boolean.TRUE.equals(future.get())) {
                successes++;
            }
        }
        executor.shutdown();

        assertThat(successes).isEqualTo(1);
        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    void loginRefreshRotationReplayDetectionAndLogoutWork() throws Exception {
        completeSetup();

        String badLogin = """
            { "email": "elena@pulseops.io", "password": "WrongPassword!99" }
            """;
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(badLogin))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.title").value("Authentication Failed"));

        String validLogin = """
            { "email": "elena@pulseops.io", "password": "StrongAdminPassword!123" }
            """;
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(validLogin))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andReturn();

        Cookie initialCookie = loginResult.getResponse().getCookie(AuthSessionService.REFRESH_COOKIE_NAME);
        assertThat(initialCookie).isNotNull();

        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                .cookie(initialCookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andReturn();

        Cookie rotatedCookie = refreshResult.getResponse().getCookie(AuthSessionService.REFRESH_COOKIE_NAME);
        assertThat(rotatedCookie).isNotNull();
        assertThat(rotatedCookie.getValue()).isNotEqualTo(initialCookie.getValue());

        // Replaying the revoked initial cookie triggers reuse detection and invalidates active tokens.
        mockMvc.perform(post("/api/v1/auth/refresh")
                .cookie(initialCookie))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/refresh")
                .cookie(rotatedCookie))
            .andExpect(status().isUnauthorized());

        // Fresh login + logout clears and revokes session.
        MvcResult secondLogin = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(validLogin))
            .andExpect(status().isOk())
            .andReturn();
        Cookie secondCookie = secondLogin.getResponse().getCookie(AuthSessionService.REFRESH_COOKIE_NAME);

        mockMvc.perform(post("/api/v1/auth/logout")
                .cookie(secondCookie))
            .andExpect(status().isNoContent())
            .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));

        mockMvc.perform(post("/api/v1/auth/refresh")
                .cookie(secondCookie))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void concurrentRefreshRequestsAllowOnlyOneRotationAndRevokeReplaySession() throws Exception {
        AuthSessionService.SessionBundle initialSession = completeSetup();
        String refreshToken = initialSession.refreshCookie().getValue();

        int threads = 2;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> futures = new ArrayList<>();

        try {
            for (int i = 0; i < threads; i++) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    try {
                        authService.refresh(refreshToken);
                        return true;
                    } catch (UnauthorizedException ex) {
                        return false;
                    }
                }));
            }

            ready.await();
            start.countDown();

            int successes = 0;
            for (Future<Boolean> future : futures) {
                if (Boolean.TRUE.equals(future.get())) {
                    successes++;
                }
            }

            assertThat(successes).isEqualTo(1);
            assertThat(refreshTokenRepository.findAll())
                .hasSize(2)
                .allMatch(token -> token.getRevokedAt() != null);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void publicRegistrationRespectsWorkspacePolicyAndAssignsViewerRole() throws Exception {
        AuthSessionService.SessionBundle adminSession = completeSetup();
        String adminToken = adminSession.response().accessToken();

        String registerPayload = """
            {
              "fullName": "Marcus Chen",
              "email": "marcus@pulseops.io",
              "password": "ViewerPassword!1234"
            }
            """;

        // Disabled by default
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerPayload))
            .andExpect(status().isForbidden());

        // Admin enables registration
        mockMvc.perform(patch("/api/v1/workspace")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "registrationEnabled": true }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.registrationEnabled").value(true));

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.user.role").value(Role.VIEWER.name()));

        // Duplicate email rejected
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerPayload))
            .andExpect(status().isConflict());
    }

    private AuthSessionService.SessionBundle completeSetup() {
        return setupService.initializeFirstAdmin(new SetupAdminRequest(
            "Elena Vance",
            "elena@pulseops.io",
            "StrongAdminPassword!123",
            "PulseOps AI",
            "Production",
            "prod · us-east-1"
        ));
    }
}
