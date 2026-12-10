package com.scentstation.controller;

import com.scentstation.common.security.CurrentUserService;
import com.scentstation.config.SecurityConfig;
import com.scentstation.dto.response.AlertResponse;
import com.scentstation.entity.AlertStatus;
import com.scentstation.repository.UserRepository;
import com.scentstation.service.AlertService;
import com.scentstation.service.JwtService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AlertController.class)
@Import(SecurityConfig.class)
class AlertControllerSecurityTest {

    private static final String BASE = "/api/v1/alerts";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AlertService alertService;

    @MockitoBean
    private CurrentUserService currentUserService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @ParameterizedTest
    @ValueSource(strings = {
            "BRAND_ADMIN",
            "OPERATIONS_MANAGER",
            "TECHNICIAN",
            "INVENTORY_STAFF"
    })
    void authorizedRolesCanListAlerts(String role)
            throws Exception {

        when(currentUserService.getCurrentTenantId())
                .thenReturn(1L);

        when(alertService.getAlerts(
                eq(1L),
                eq(AlertStatus.OPEN),
                eq(10L),
                any(Pageable.class)))
                .thenReturn(Page.empty());

        mockMvc.perform(get(BASE)
                        .param("status", "OPEN")
                        .param("machineId", "10")
                        .with(user("tester").roles(role)))
                .andExpect(status().isOk());

        verify(alertService).getAlerts(
                eq(1L),
                eq(AlertStatus.OPEN),
                eq(10L),
                any(Pageable.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "OPERATIONS_MANAGER",
            "TECHNICIAN",
            "INVENTORY_STAFF"
    })
    void authorizedRolesCanManageAlerts(String role)
            throws Exception {

        when(currentUserService.getCurrentTenantId())
                .thenReturn(1L);

        when(currentUserService.getCurrentUserId())
                .thenReturn(5L);

        when(alertService.acknowledge(100L, 1L, 5L))
                .thenReturn(mock(AlertResponse.class));

        when(alertService.resolve(100L, 1L, 5L, java.util.Set.of(role)))
                .thenReturn(mock(AlertResponse.class));

        when(alertService.dismiss(100L, 1L, 5L, java.util.Set.of(role)))
                .thenReturn(mock(AlertResponse.class));

        mockMvc.perform(post(BASE + "/100/acknowledge")
                        .with(user("tester").roles(role)))
                .andExpect(status().isOk());

        mockMvc.perform(post(BASE + "/100/resolve")
                        .with(user("tester").roles(role)))
                .andExpect(status().isOk());

        mockMvc.perform(post(BASE + "/100/dismiss")
                        .with(user("tester").roles(role)))
                .andExpect(role.equals("OPERATIONS_MANAGER") ? status().isOk() : status().isForbidden());

        verify(alertService).acknowledge(100L, 1L, 5L);
        verify(alertService).resolve(100L, 1L, 5L, java.util.Set.of(role));
        verify(alertService, times(role.equals("OPERATIONS_MANAGER") ? 1 : 0)).dismiss(100L, 1L, 5L, java.util.Set.of(role));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "BRAND_ADMIN",
            "PLATFORM_SUPER_ADMIN"
    })
    void unauthorizedRolesCannotManageAlerts(String role)
            throws Exception {

        String[] actions = {
                "acknowledge",
                "resolve",
                "dismiss"
        };

        for (String action : actions) {

            mockMvc.perform(post(BASE + "/100/" + action)
                            .with(user("tester").roles(role)))
                    .andExpect(status().isForbidden());
        }

        verifyNoInteractions(alertService);
    }

    @Test
    void platformAdminCannotListTenantAlertsWithoutTenantSelection()
            throws Exception {

        when(currentUserService.isPlatformAdmin()).thenReturn(true);

        mockMvc.perform(get(BASE)
                        .with(user("admin")
                                .roles("PLATFORM_SUPER_ADMIN")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(alertService);
    }

    @Test
    void unauthenticatedUserShouldReceive401()
            throws Exception {

        mockMvc.perform(get(BASE))
                .andExpect(status().isUnauthorized());

        String[] actions = {
                "acknowledge",
                "resolve",
                "dismiss"
        };

        for (String action : actions) {

            mockMvc.perform(post(BASE + "/100/" + action))
                    .andExpect(status().isUnauthorized());
        }

        verifyNoInteractions(alertService);
    }

    @Test
    void accountWithoutTenantCannotListAlerts()
            throws Exception {

        when(currentUserService.getCurrentTenantId())
                .thenReturn(null);

        mockMvc.perform(get(BASE)
                        .with(user("tester").roles("BRAND_ADMIN")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(alertService);
    }

    @Test
    void accountWithoutTenantCannotManageAlerts()
            throws Exception {

        when(currentUserService.getCurrentTenantId())
                .thenReturn(null);

        mockMvc.perform(post(BASE + "/100/acknowledge")
                        .with(user("tester")
                                .roles("OPERATIONS_MANAGER")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(alertService);
    }

    @Test
    void crossTenantAlertCannotBeAcknowledged()
            throws Exception {

        when(currentUserService.getCurrentTenantId())
                .thenReturn(2L);

        when(currentUserService.getCurrentUserId())
                .thenReturn(20L);

        when(alertService.acknowledge(100L, 2L, 20L))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alert not found"
                ));

        mockMvc.perform(post(BASE + "/100/acknowledge")
                        .with(user("ops2")
                                .roles("OPERATIONS_MANAGER")))
                .andExpect(status().isNotFound());

        verify(alertService).acknowledge(100L, 2L, 20L);
    }

    @Test
    void crossTenantAlertCannotBeResolved()
            throws Exception {

        when(currentUserService.getCurrentTenantId())
                .thenReturn(2L);

        when(currentUserService.getCurrentUserId())
                .thenReturn(20L);

        when(alertService.resolve(100L, 2L, 20L, java.util.Set.of("OPERATIONS_MANAGER")))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alert not found"
                ));

        mockMvc.perform(post(BASE + "/100/resolve")
                        .with(user("ops2")
                                .roles("OPERATIONS_MANAGER")))
                .andExpect(status().isNotFound());
    }

    @Test
    void crossTenantAlertCannotBeDismissed()
            throws Exception {

        when(currentUserService.getCurrentTenantId())
                .thenReturn(2L);

        when(currentUserService.getCurrentUserId())
                .thenReturn(20L);

        when(alertService.dismiss(100L, 2L, 20L, java.util.Set.of("OPERATIONS_MANAGER")))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alert not found"
                ));

        mockMvc.perform(post(BASE + "/100/dismiss")
                        .with(user("ops2")
                                .roles("OPERATIONS_MANAGER")))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidStatusShouldReturn400()
            throws Exception {

        mockMvc.perform(get(BASE)
                        .param("status", "INVALID_STATUS")
                        .with(user("tester").roles("BRAND_ADMIN")))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(alertService);
    }

    @Test
    void invalidAlertTransitionShouldReturn400()
            throws Exception {

        when(currentUserService.getCurrentTenantId())
                .thenReturn(1L);

        when(currentUserService.getCurrentUserId())
                .thenReturn(5L);

        when(alertService.acknowledge(100L, 1L, 5L))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid alert status transition"
                ));

        mockMvc.perform(post(BASE + "/100/acknowledge")
                        .with(user("tester")
                                .roles("OPERATIONS_MANAGER")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void clientCannotOverrideTenantId() throws Exception {
        when(currentUserService.getCurrentTenantId()).thenReturn(1L);

        mockMvc.perform(get(BASE)
                        .param("tenantId", "999")
                        .with(user("tester").roles("BRAND_ADMIN")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(alertService);
    }

    @Test
    void clientCannotOverrideTenantOrUserId()
            throws Exception {

        when(currentUserService.getCurrentTenantId())
                .thenReturn(1L);

        when(currentUserService.getCurrentUserId())
                .thenReturn(5L);

        when(alertService.acknowledge(100L, 1L, 5L))
                .thenReturn(mock(AlertResponse.class));

        mockMvc.perform(post(BASE + "/100/acknowledge")
                        .param("tenantId", "999")
                        .param("userId", "999")
                        .with(user("tester")
                                .roles("OPERATIONS_MANAGER")))
                .andExpect(status().isOk());

        verify(alertService).acknowledge(100L, 1L, 5L);

        verify(alertService, never())
                .acknowledge(100L, 999L, 999L);
    }
    @Test
    void platformAdminCanReadSelectedTenant() throws Exception {
        when(currentUserService.isPlatformAdmin()).thenReturn(true);
        when(alertService.getAlerts(eq(2L), isNull(), isNull(), any(Pageable.class))).thenReturn(Page.empty());
        mockMvc.perform(get(BASE).param("tenantId", "2").with(user("admin").roles("PLATFORM_SUPER_ADMIN")))
                .andExpect(status().isOk());
        verify(alertService).getAlerts(eq(2L), isNull(), isNull(), any(Pageable.class));
    }

    @Test
    void tenantUserCannotOverrideAlertScope() throws Exception {
        when(currentUserService.getCurrentTenantId()).thenReturn(1L);
        mockMvc.perform(get(BASE).param("tenantId", "2").with(user("brand").roles("BRAND_ADMIN")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(alertService);
    }
    @Test
    void inventoryCanReadMachineOptionsWithinTenant() throws Exception {
        when(currentUserService.getCurrentTenantId()).thenReturn(1L);
        when(alertService.machineOptions(1L)).thenReturn(java.util.List.of(
                new com.scentstation.dto.response.AlertMachineOption(10L, "M-10", 3L, "Location")));
        mockMvc.perform(get(BASE + "/machine-options").with(user("stock").roles("INVENTORY_STAFF")))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].machineId").value(10));
        mockMvc.perform(get(BASE + "/machine-options").param("tenantId", "2")
                .with(user("stock").roles("INVENTORY_STAFF"))).andExpect(status().isForbidden());
        verify(alertService, times(1)).machineOptions(1L);
    }

    @Test
    void inventoryCannotResolveTechnicalAlertThroughApi() throws Exception {
        when(currentUserService.getCurrentTenantId()).thenReturn(1L);
        when(currentUserService.getCurrentUserId()).thenReturn(5L);
        when(alertService.resolve(100L, 1L, 5L, java.util.Set.of("INVENTORY_STAFF")))
                .thenThrow(new org.springframework.security.access.AccessDeniedException("Cannot resolve this alert type"));
        mockMvc.perform(post(BASE + "/100/resolve").with(user("stock").roles("INVENTORY_STAFF")))
                .andExpect(status().isForbidden());
    }
}
