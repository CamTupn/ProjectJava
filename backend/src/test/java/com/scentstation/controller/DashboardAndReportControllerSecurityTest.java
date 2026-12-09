package com.scentstation.controller;

import com.scentstation.config.SecurityConfig;
import com.scentstation.dto.request.ReportGroupBy;
import com.scentstation.dto.response.*;
import com.scentstation.repository.UserRepository;
import com.scentstation.service.DashboardService;
import com.scentstation.service.JwtService;
import com.scentstation.service.ReportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({DashboardController.class, ReportController.class})
@Import(SecurityConfig.class)
class DashboardAndReportControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DashboardService dashboardService;

    @MockitoBean
    private ReportService reportService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/overview"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/reports/revenue"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void opsManager_forbiddenOnRevenueAndTenants() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/revenue")
                        .with(user("ops").roles("OPERATIONS_MANAGER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/reports/revenue")
                        .with(user("ops").roles("OPERATIONS_MANAGER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/reports/tenants")
                        .with(user("ops").roles("OPERATIONS_MANAGER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void brandAdmin_allowedOnRevenue_forbiddenOnTenants() throws Exception {
        when(dashboardService.getRevenue(null, null, null, null, null))
                .thenReturn(new RevenueDashboardResponse(
                        LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 8),
                        "Asia/Ho_Chi_Minh", "paid_at", "VND",
                        5L, new BigDecimal("250000"), List.of(), 0L, BigDecimal.ZERO, List.of(), List.of()));

        mockMvc.perform(get("/api/v1/dashboard/revenue")
                        .with(user("brand").roles("BRAND_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.successfulPaymentAmount").value(250000));

        mockMvc.perform(get("/api/v1/reports/tenants")
                        .with(user("brand").roles("BRAND_ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void technician_allowedOperationalDashboards_butNotReports() throws Exception {
        when(dashboardService.getMaintenance(null, null, null))
                .thenReturn(new MaintenanceDashboardResponse(
                        "OWN_ASSIGNED", 2L, 0L, 1L, 1L, 0L, 0L, 0L, 0L, 2L, Map.of()));

        mockMvc.perform(get("/api/v1/dashboard/maintenance")
                        .with(user("tech").roles("TECHNICIAN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scope").value("OWN_ASSIGNED"));

        when(dashboardService.getMachines(null, null, null))
                .thenReturn(new MachineDashboardResponse(0L, 0L, 0L, Map.of()));
        mockMvc.perform(get("/api/v1/dashboard/machines")
                        .with(user("tech").roles("TECHNICIAN")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/dashboard/dispense")
                        .with(user("tech").roles("TECHNICIAN")))
                .andExpect(status().isOk());
        for (String endpoint : List.of("orders", "revenue", "alerts")) {
            mockMvc.perform(get("/api/v1/dashboard/" + endpoint)
                            .with(user("tech").roles("TECHNICIAN")))
                    .andExpect(status().isForbidden());
        }
        for (String endpoint : List.of("machines", "dispense", "revenue", "tenants")) {
            mockMvc.perform(get("/api/v1/reports/" + endpoint)
                            .with(user("tech").roles("TECHNICIAN")))
                    .andExpect(status().isForbidden());
        }

        mockMvc.perform(get("/api/v1/dashboard/inventory")
                        .with(user("tech").roles("TECHNICIAN")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/reports/orders")
                        .with(user("tech").roles("TECHNICIAN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void inventoryStaff_allowedOnlyInventoryAndOverview_forbiddenOnOthers() throws Exception {
        when(dashboardService.getInventory(null, null, null))
                .thenReturn(new InventoryDashboardResponse(8L, 5L, 2L, 1L, 0L, List.of()));

        mockMvc.perform(get("/api/v1/dashboard/inventory")
                        .with(user("inv").roles("INVENTORY_STAFF")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalSlots").value(8));

        mockMvc.perform(get("/api/v1/dashboard/revenue")
                        .with(user("inv").roles("INVENTORY_STAFF")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/dashboard/maintenance")
                        .with(user("inv").roles("INVENTORY_STAFF")))
                .andExpect(status().isForbidden());
    }

    @Test
    void superAdmin_allowedOnTenantsReport() throws Exception {
        when(reportService.getTenantReport(any(), any(), any(), any(Integer.class), any(Integer.class)))
                .thenReturn(PageResponse.of(List.of(), 0, 20, 0));

        mockMvc.perform(get("/api/v1/reports/tenants")
                        .with(user("superadmin").roles("PLATFORM_SUPER_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void invalidFilter_returns400() throws Exception {
        when(reportService.getRevenueReport(any(), any(), any(), any(), any(), any()))
                .thenThrow(new IllegalArgumentException("'from' date must be on or before 'to' date"));

        mockMvc.perform(get("/api/v1/reports/revenue")
                        .param("from", "2026-12-10")
                        .param("to", "2026-12-01")
                        .with(user("brand").roles("BRAND_ADMIN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/v1/reports/revenue")
                        .param("groupBy", "INVALID")
                        .with(user("brand").roles("BRAND_ADMIN")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void crossTenantAccess_returns403() throws Exception {
        when(dashboardService.getMachines(2L, null, null))
                .thenThrow(new AccessDeniedException("Cross-tenant access is not allowed"));

        mockMvc.perform(get("/api/v1/dashboard/machines")
                        .param("tenantId", "2")
                        .with(user("brand").roles("BRAND_ADMIN")))
                .andExpect(status().isForbidden());
    }
}
