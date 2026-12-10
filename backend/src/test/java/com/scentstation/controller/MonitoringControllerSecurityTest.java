package com.scentstation.controller;

import com.scentstation.common.security.CurrentUserService;
import com.scentstation.config.SecurityConfig;
import com.scentstation.dto.response.MonitoringOverviewResponse;
import com.scentstation.dto.response.MachineMonitoringResponse;
import com.scentstation.repository.UserRepository;
import com.scentstation.service.JwtService;
import com.scentstation.service.MonitoringService;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MonitoringController.class)
@Import(SecurityConfig.class)
class MonitoringControllerSecurityTest {

    private static final String BASE = "/api/v1/monitoring";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MonitoringService monitoringService;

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
            "TECHNICIAN"
    })
    void authorizedRolesCanAccessMonitoring(String role)
            throws Exception {

        when(currentUserService.getCurrentTenantId())
                .thenReturn(1L);

        when(monitoringService.getOverview(1L))
                .thenReturn(
                        MonitoringOverviewResponse.builder()
                                .totalMachines(2)
                                .onlineMachines(1)
                                .offlineMachines(1)
                                .build()
                );

        when(monitoringService.getMachineMonitoring(10L, 1L))
                .thenReturn(
                        MachineMonitoringResponse.builder()
                                .machineId(10L)
                                .connectionStatus("ONLINE")
                                .operationalStatus("ACTIVE")
                                .build()
                );

        when(monitoringService.getSensorReadings(
                eq(10L), eq(1L), any(Pageable.class)))
                .thenReturn(Page.empty());

        when(monitoringService.getDeviceEvents(
                eq(10L), eq(1L), any(Pageable.class)))
                .thenReturn(Page.empty());

        mockMvc.perform(get(BASE + "/overview")
                        .with(user("tester").roles(role)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMachines").value(2));

        mockMvc.perform(get(BASE + "/machines/10")
                        .with(user("tester").roles(role)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.machineId").value(10));

        mockMvc.perform(get(BASE + "/machines/10/sensor-readings")
                        .with(user("tester").roles(role)))
                .andExpect(status().isOk());

        mockMvc.perform(get(BASE + "/machines/10/device-events")
                        .with(user("tester").roles(role)))
                .andExpect(status().isOk());

        verify(monitoringService).getOverview(1L);
        verify(monitoringService).getMachineMonitoring(10L, 1L);

        verify(monitoringService).getSensorReadings(
                eq(10L), eq(1L), any(Pageable.class));

        verify(monitoringService).getDeviceEvents(
                eq(10L), eq(1L), any(Pageable.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "INVENTORY_STAFF"
    })
    void unauthorizedRolesCannotAccessMonitoring(String role)
            throws Exception {

        String[] paths = {
                "/overview",
                "/machines/10",
                "/machines/10/sensor-readings",
                "/machines/10/device-events"
        };

        for (String path : paths) {

            mockMvc.perform(get(BASE + path)
                            .with(user("tester").roles(role)))
                    .andExpect(status().isForbidden());
        }

        verifyNoInteractions(monitoringService);
    }

    @Test
    void unauthenticatedUserShouldReceive401()
            throws Exception {

        String[] paths = {
                "/overview",
                "/machines/10",
                "/machines/10/sensor-readings",
                "/machines/10/device-events"
        };

        for (String path : paths) {

            mockMvc.perform(get(BASE + path))
                    .andExpect(status().isUnauthorized());
        }

        verifyNoInteractions(monitoringService);
    }

    @Test
    void accountWithoutTenantShouldReceive403()
            throws Exception {

        when(currentUserService.getCurrentTenantId())
                .thenReturn(null);

        mockMvc.perform(get(BASE + "/overview")
                        .with(user("tester").roles("BRAND_ADMIN")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(monitoringService);
    }

    @Test
    void crossTenantMachineShouldReturn404()
            throws Exception {

        when(currentUserService.getCurrentTenantId())
                .thenReturn(2L);

        when(monitoringService.getMachineMonitoring(10L, 2L))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Machine not found"
                ));

        mockMvc.perform(get(BASE + "/machines/10")
                        .with(user("brand2").roles("BRAND_ADMIN")))
                .andExpect(status().isNotFound());

        verify(monitoringService)
                .getMachineMonitoring(10L, 2L);
    }

    @Test
    void crossTenantSensorReadingsShouldReturn404()
            throws Exception {

        when(currentUserService.getCurrentTenantId())
                .thenReturn(2L);

        when(monitoringService.getSensorReadings(
                eq(10L), eq(2L), any(Pageable.class)))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Machine not found"
                ));

        mockMvc.perform(get(BASE + "/machines/10/sensor-readings")
                        .with(user("brand2").roles("BRAND_ADMIN")))
                .andExpect(status().isNotFound());
    }

    @Test
    void crossTenantDeviceEventsShouldReturn404()
            throws Exception {

        when(currentUserService.getCurrentTenantId())
                .thenReturn(2L);

        when(monitoringService.getDeviceEvents(
                eq(10L), eq(2L), any(Pageable.class)))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Machine not found"
                ));

        mockMvc.perform(get(BASE + "/machines/10/device-events")
                        .with(user("brand2").roles("BRAND_ADMIN")))
                .andExpect(status().isNotFound());
    }

    @Test
    void clientCannotOverrideTenantId() throws Exception {
        when(currentUserService.getCurrentTenantId()).thenReturn(1L);

        mockMvc.perform(get(BASE + "/overview")
                        .param("tenantId", "999")
                        .with(user("brand1").roles("BRAND_ADMIN")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(monitoringService);
    }
    @Test
    void platformAdminCanReadSelectedTenantOnly() throws Exception {
        when(currentUserService.isPlatformAdmin()).thenReturn(true);
        when(monitoringService.getOverview(2L)).thenReturn(MonitoringOverviewResponse.builder().build());
        mockMvc.perform(get(BASE + "/overview").param("tenantId", "2")
                .with(user("admin").roles("PLATFORM_SUPER_ADMIN"))).andExpect(status().isOk());
        mockMvc.perform(get(BASE + "/overview").with(user("admin").roles("PLATFORM_SUPER_ADMIN")))
                .andExpect(status().isForbidden());
        verify(monitoringService).getOverview(2L);
        verifyNoMoreInteractions(monitoringService);
    }

    @Test
    void tenantUserCannotOverrideScope() throws Exception {
        when(currentUserService.getCurrentTenantId()).thenReturn(1L);
        for (String path : new String[]{"/overview", "/machines/10", "/machines/10/sensor-readings", "/machines/10/device-events"}) {
            mockMvc.perform(get(BASE + path).param("tenantId", "2")
                    .with(user("brand").roles("BRAND_ADMIN"))).andExpect(status().isForbidden());
        }
        verifyNoInteractions(monitoringService);
    }
}
