package com.pulseops.identity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pulseops.identity.dto.CreateUserRequest;
import com.pulseops.identity.dto.LoginRequest;
import com.pulseops.identity.dto.SetupAdminRequest;
import com.pulseops.identity.domain.Role;
import com.pulseops.identity.repository.RefreshTokenRepository;
import com.pulseops.identity.repository.UserRepository;
import com.pulseops.identity.service.AuthService;
import com.pulseops.identity.service.AuthSessionService;
import com.pulseops.identity.service.SetupService;
import com.pulseops.identity.service.UserManagementService;
import com.pulseops.workspace.domain.WorkspaceSettings;
import com.pulseops.workspace.repository.WorkspaceSettingsRepository;
import java.time.Instant;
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
class UserManagementRbacIntegrationTests {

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
    private UserManagementService userManagementService;

    @Autowired
    private AuthService authService;

    private String adminId;
    private String adminToken;

    @BeforeEach
    void setupWorkspaceAndAdmin() {
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
        WorkspaceSettings settings = workspaceRepository.findById(WorkspaceSettingsRepository.SINGLETON_ID)
            .orElseThrow();
        settings.setSetupCompleted(false);
        settings.setSetupCompletedAt(null);
        settings.setRegistrationEnabled(false);
        settings.setUpdatedAt(Instant.now());
        workspaceRepository.save(settings);

        AuthSessionService.SessionBundle adminSession = setupService.initializeFirstAdmin(new SetupAdminRequest(
            "Elena Vance",
            "admin@pulseops.io",
            "StrongAdminPassword!123",
            "PulseOps AI",
            "Production",
            "prod · us-east-1"
        ));
        adminId = adminSession.response().user().id().toString();
        adminToken = adminSession.response().accessToken();
    }

    @Test
    void enforcesAuthenticationAndRoleBasedAuthorization() throws Exception {
        // Unauthenticated calls return 401 ProblemDetail
        mockMvc.perform(get("/api/v1/users"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.title").value("Unauthorized"));

        mockMvc.perform(get("/api/v1/workspace"))
            .andExpect(status().isUnauthorized());

        // Provision an ENGINEER user as ADMIN
        MvcResult createdResult = mockMvc.perform(post("/api/v1/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "fullName": "Priya Patel",
                      "email": "priya@pulseops.io",
                      "password": "EngineerPassword!123",
                      "role": "ENGINEER"
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.role").value("ENGINEER"))
            .andExpect(jsonPath("$.passwordHash").doesNotExist())
            .andReturn();

        JsonNode createdUser = objectMapper.readTree(createdResult.getResponse().getContentAsString());
        String engineerId = createdUser.get("id").asText();

        String engineerToken = authService.login(new LoginRequest("priya@pulseops.io", "EngineerPassword!123"))
            .response()
            .accessToken();

        // ENGINEER can read workspace summary, but cannot access admin user/workspace mutations
        mockMvc.perform(get("/api/v1/workspace")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + engineerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("PulseOps AI"));

        mockMvc.perform(get("/api/v1/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + engineerToken))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.title").value("Access Denied"));

        mockMvc.perform(patch("/api/v1/workspace")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + engineerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "name": "Hacked" }
                    """))
            .andExpect(status().isForbidden());

        // Disabling ENGINEER immediately blocks further requests using their existing JWT
        mockMvc.perform(patch("/api/v1/users/" + engineerId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "status": "DISABLED" }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DISABLED"));

        mockMvc.perform(get("/api/v1/auth/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + engineerToken))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void preventsDemotingOrDisablingLastActiveAdmin() throws Exception {
        mockMvc.perform(patch("/api/v1/users/" + adminId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "role": "ENGINEER" }
                    """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("Cannot demote or disable the last active administrator."));

        mockMvc.perform(patch("/api/v1/users/" + adminId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "status": "DISABLED" }
                    """))
            .andExpect(status().isConflict());

        // Creating a second ADMIN permits demoting the first one
        userManagementService.createUser(new CreateUserRequest(
            "Second Admin",
            "admin2@pulseops.io",
            "SecondAdminPass!123",
            Role.ADMIN
        ));

        mockMvc.perform(patch("/api/v1/users/" + adminId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "role": "ENGINEER" }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("ENGINEER"));
    }
}
