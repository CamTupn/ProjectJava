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

        when(alertService.resolve(100L, 1L, 5L))
                .thenReturn(mock(AlertResponse.class));

        when(alertService.dismiss(100L, 1L, 5L))
                .thenReturn(mock(AlertResponse.class));

        mockMvc.perform(post(BASE + "/100/acknowledge")
                        .with(user("tester").roles(role)))
                .andExpect(status().isOk());

        mockMvc.perform(post(BASE + "/100/resolve")
                        .with(user("tester").roles(role)))
                .andExpect(status().isOk());

        mockMvc.perform(post(BASE + "/100/dismiss")
                        .with(user("tester").roles(role)))
                .andExpect(status().isOk());

        verify(alertService).acknowledge(100L, 1L, 5L);
        verify(alertService).resolve(100L, 1L, 5L);
        verify(alertService).dismiss(100L, 1L, 5L);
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
    void platformAdminCannotListTenantAlerts()
            throws Exception {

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

        when(alertService.resolve(100L, 2L, 20L))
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

        when(alertService.dismiss(100L, 2L, 20L))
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
    void clientCannotOverrideTenantId()
            throws Exception {

        when(currentUserService.getCurrentTenantId())
                .thenReturn(1L);

        when(alertService.getAlerts(
                eq(1L),
                isNull(),
                isNull(),
                any(Pageable.class)))
                .thenReturn(Page.empty());

        mockMvc.perform(get(BASE)
                        .param("tenantId", "999")
                        .with(user("tester").roles("BRAND_ADMIN")))
                .andExpect(status().isOk());

        verify(alertService).getAlerts(
                eq(1L),
                isNull(),
                isNull(),
                any(Pageable.class));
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
}
