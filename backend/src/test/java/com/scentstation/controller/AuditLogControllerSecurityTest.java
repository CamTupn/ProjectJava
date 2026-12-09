package com.scentstation.controller;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.scentstation.config.SecurityConfig;
import com.scentstation.dto.request.AuditLogFilterRequest;
import com.scentstation.dto.response.AuditLogResponse;
import com.scentstation.repository.UserRepository;
import com.scentstation.service.AuditLogService;
import com.scentstation.service.JwtService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuditLogController.class)
@Import(SecurityConfig.class)
class AuditLogControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuditLogService auditLogService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @ParameterizedTest
    @ValueSource(strings = {"PLATFORM_SUPER_ADMIN", "BRAND_ADMIN"})
    void authorizedRolesCanReadAuditLogsAndDetail(String role) throws Exception {
        AuditLogResponse response = new AuditLogResponse(
                101L,
                1L,
                5L,
                "CHANGE_USER_STATUS",
                "USER",
                18L,
                Map.of("status", "ACTIVE"),
                Map.of("status", "INACTIVE"),
                LocalDateTime.of(2026, 12, 6, 1, 0, 0)
        );
        when(auditLogService.getAuditLogs(any(AuditLogFilterRequest.class)))
                .thenReturn(new PageImpl<>(List.of(response)));
        when(auditLogService.getAuditLogById(101L)).thenReturn(response);

        mockMvc.perform(get("/api/v1/audit-logs")
                        .param("action", "CHANGE_USER_STATUS")
                        .param("page", "0")
                        .param("size", "20")
                        .with(user("tester").roles(role)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].id").value(101))
                .andExpect(jsonPath("$.data.content[0].actorUserId").value(5));

        mockMvc.perform(get("/api/v1/audit-logs/101")
                        .with(user("tester").roles(role)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(101));

        verify(auditLogService).getAuditLogs(any(AuditLogFilterRequest.class));
        verify(auditLogService).getAuditLogById(101L);
    }

    @ParameterizedTest
    @ValueSource(strings = {"OPERATIONS_MANAGER", "TECHNICIAN", "INVENTORY_STAFF"})
    void unauthorizedRolesCannotReadAuditLogs(String role) throws Exception {
        mockMvc.perform(get("/api/v1/audit-logs")
                        .with(user("tester").roles(role)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/audit-logs/101")
                        .with(user("tester").roles(role)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(auditLogService);
    }

    @Test
    void unauthenticatedRequestsReturnUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/audit-logs"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/audit-logs/101"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(auditLogService);
    }

    @Test
    void crossTenantAuditLogAccessReturnsForbidden() throws Exception {
        when(auditLogService.getAuditLogById(101L))
                .thenThrow(new AccessDeniedException("You do not have permission to access this audit log"));

        mockMvc.perform(get("/api/v1/audit-logs/101")
                        .with(user("brand2").roles("BRAND_ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidQueryParamReturnsBadRequest() throws Exception {
        when(auditLogService.getAuditLogs(any(AuditLogFilterRequest.class)))
                .thenThrow(new IllegalArgumentException("Invalid audit action: BAD"));

        mockMvc.perform(get("/api/v1/audit-logs")
                        .param("action", "BAD")
                        .with(user("superadmin").roles("PLATFORM_SUPER_ADMIN")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void auditLogEndpointsAreAppendOnlyFromApi() throws Exception {
        int postStatus = mockMvc.perform(post("/api/v1/audit-logs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"CREATE_USER\"}")
                        .with(user("superadmin").roles("PLATFORM_SUPER_ADMIN")))
                .andReturn()
                .getResponse()
                .getStatus();

        int deleteStatus = mockMvc.perform(delete("/api/v1/audit-logs/101")
                        .with(user("superadmin").roles("PLATFORM_SUPER_ADMIN")))
                .andReturn()
                .getResponse()
                .getStatus();

        assertTrue(postStatus >= 400);
        assertTrue(deleteStatus >= 400);
        verifyNoInteractions(auditLogService);
    }
}
