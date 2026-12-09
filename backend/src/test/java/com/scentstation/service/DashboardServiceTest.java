package com.scentstation.service;

import com.scentstation.dto.response.*;
import com.scentstation.repository.DashboardReportRepository;
import com.scentstation.service.AnalyticsScopeService.DateRange;
import com.scentstation.service.AnalyticsScopeService.ResolvedScope;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private AnalyticsScopeService scopeService;

    @Mock
    private DashboardReportRepository reportRepository;

    private DashboardService dashboardService;

    private static final DateRange TODAY_RANGE = new DateRange(
            LocalDate.of(2026, 12, 8),
            LocalDate.of(2026, 12, 8),
            LocalDateTime.of(2026, 12, 7, 17, 0),
            LocalDateTime.of(2026, 12, 8, 17, 0)
    );

    @BeforeEach
    void setUp() {
        dashboardService = new DashboardService(scopeService, reportRepository);
    }

    @Test
    void machines_separatesConnectionAndOperationalStatus() {
        ResolvedScope scope = brandAdminScope(1L);
        when(scopeService.resolveScope(null, null, null)).thenReturn(scope);
        when(reportRepository.fetchMachineStatusCounts(1L, null, null)).thenReturn(List.of(
                new Object[]{"ONLINE", "ACTIVE", 4L},
                new Object[]{"OFFLINE", "MAINTENANCE", 2L},
                new Object[]{"OFFLINE", "ERROR", 1L}
        ));

        MachineDashboardResponse res = dashboardService.getMachines(null, null, null);
        assertEquals(7L, res.total());
        assertEquals(4L, res.online());
        assertEquals(3L, res.offline());
        assertEquals(4L, res.byOperationalStatus().get("ACTIVE"));
        assertEquals(2L, res.byOperationalStatus().get("MAINTENANCE"));
        assertEquals(1L, res.byOperationalStatus().get("ERROR"));
        assertEquals(0L, res.byOperationalStatus().get("DISABLED"));
    }

    @Test
    void revenue_usesBigDecimal_keepsRefundedSeparate_andHandlesEmpty() {
        ResolvedScope scope = brandAdminScope(1L);
        when(scopeService.resolveScope(null, null, null)).thenReturn(scope);
        when(scopeService.resolveDateRange(null, null, 0)).thenReturn(TODAY_RANGE);
        when(reportRepository.fetchPaymentSummary(eq(1L), eq(null), eq(null), any(), any())).thenReturn(List.of(
                new Object[]{"VND", "SUCCESS", 110L, new BigDecimal("550000.00"), "PAYOS"},
                new Object[]{"VND", "REFUNDED", 2L, new BigDecimal("10000.00"), "PAYOS"},
                new Object[]{"USD", "REFUNDED", 1L, new BigDecimal("10.00"), "PAYOS"},
                new Object[]{"VND", "SUCCESS", 8L, new BigDecimal("40000.00"), "MOCK"},
                new Object[]{"VND", "SUCCESS", 1L, new BigDecimal("6000.00"), "DEMO_GATEWAY"},
                new Object[]{"VND", "SUCCESS", 1L, new BigDecimal("9000.00"), "UNKNOWN"}
        ));

        RevenueDashboardResponse res = dashboardService.getRevenue(null, null, null, null, null);
        assertEquals("VND", res.currency());
        assertEquals(110L, res.successfulPaymentCount());
        assertEquals(new BigDecimal("550000.00"), res.successfulPaymentAmount());
        assertEquals(3L, res.refundedPaymentCount());
        assertEquals(2, res.refundedByCurrency().size());
        assertEquals(6, res.byProvider().size());
        assertEquals(new BigDecimal("10000.00"), res.refundedPaymentAmount());
    }

    @Test
    void dispense_separatesUncertainAndProcessing_handlesZeroDenominator() {
        ResolvedScope scope = brandAdminScope(1L);
        when(scopeService.resolveScope(null, null, null)).thenReturn(scope);
        when(scopeService.resolveDateRange(null, null, 0)).thenReturn(TODAY_RANGE);
        when(reportRepository.fetchDispenseStatusCounts(eq(1L), eq(null), eq(null), any(), any())).thenReturn(List.of(
                new Object[]{"SUCCESS", 6L, "CUSTOMER_ORDER"},
                new Object[]{"SUCCESS", 2L, "DIAGNOSTIC"},
                new Object[]{"FAILED", 2L, "CUSTOMER_ORDER"},
                new Object[]{"UNCERTAIN", 3L, "CUSTOMER_ORDER"},
                new Object[]{"PENDING", 1L, "CUSTOMER_ORDER"},
                new Object[]{"SENT", 2L, "CUSTOMER_ORDER"},
                new Object[]{"ACKNOWLEDGED", 1L, "CUSTOMER_ORDER"}
        ));

        DispenseDashboardResponse res = dashboardService.getDispense(null, null, null, null, null);
        assertEquals(17L, res.total());
        assertEquals(6L, res.byCommandType().get("CUSTOMER_ORDER").success());
        assertEquals(2L, res.byCommandType().get("DIAGNOSTIC").success());
        assertEquals(15L, res.byCommandType().get("CUSTOMER_ORDER").total());
        assertEquals(8L, res.success());
        assertEquals(2L, res.failed());
        assertEquals(3L, res.uncertain());
        assertEquals(4L, res.processing());
        assertEquals(new BigDecimal("80.00"), res.successRate());

        when(reportRepository.fetchDispenseStatusCounts(eq(1L), eq(null), eq(null), any(), any()))
                .thenReturn(List.<Object[]>of(new Object[]{"UNCERTAIN", 5L, "CUSTOMER_ORDER"}));
        DispenseDashboardResponse zeroDenom = dashboardService.getDispense(null, null, null, null, null);
        assertEquals(new BigDecimal("0.00"), zeroDenom.successRate());
    }

    @Test
    void inventory_mutuallyExclusiveCountsAndRefillList() {
        ResolvedScope scope = brandAdminScope(1L);
        when(scopeService.resolveScope(null, null, null)).thenReturn(scope);
        when(reportRepository.fetchInventorySummary(1L, null, null))
                .thenReturn(new Object[]{10L, 2L, 3L, 4L, 1L});
        when(reportRepository.fetchRefillNeededSlots(1L, null, null)).thenReturn(List.<Object[]>of(
                new Object[]{1L, "M-001", 10L, 1, 5L, "Rose",
                        BigDecimal.ZERO, new BigDecimal("100.00"), new BigDecimal("15.00"), "EMPTY"}
        ));

        InventoryDashboardResponse res = dashboardService.getInventory(null, null, null);
        assertEquals(10L, res.totalSlots());
        assertEquals(2L, res.emptySlots());
        assertEquals(3L, res.lowStockSlots());
        assertEquals(4L, res.healthySlots());
        assertEquals(1L, res.unassignedOrInactiveSlots());
        assertEquals(1, res.refillNeeded().size());
        assertEquals("EMPTY", res.refillNeeded().get(0).stockState());
    }

    @Test
    void maintenance_technicianScopedToOwnTickets() {
        ResolvedScope techScope = new ResolvedScope(
                1L, null, 30L, false,
                false, false, false, false, false, false, true, true, null);
        when(scopeService.resolveScope(null, null, null)).thenReturn(techScope);
        when(reportRepository.fetchMaintenanceCounts(1L, null, null, 30L)).thenReturn(List.of(
                new Object[]{"OPEN", 1L, 2L},
                new Object[]{"IN_PROGRESS", 1L, 1L},
                new Object[]{"RESOLVED", 1L, 3L}
        ));
        when(reportRepository.countActiveMaintenanceAssignedToUser(1L, null, null, 30L)).thenReturn(3L);

        MaintenanceDashboardResponse res = dashboardService.getMaintenance(null, null, null);
        assertEquals("OWN_ASSIGNED", res.scope());
        assertEquals(6L, res.total());
        assertEquals(0L, res.openUnassigned());
        assertEquals(2L, res.openAssigned());
        assertEquals(1L, res.inProgress());
        assertEquals(3L, res.resolved());
        assertEquals(3L, res.assignedToCurrentTechnician());
    }

    @Test
    void overview_opsManagerDoesNotReceiveRevenue_andRevenueEndpointDenied() {
        ResolvedScope opsScope = new ResolvedScope(
                1L, null, 20L, false,
                true, true, false, true, true, true, true, false, null);
        when(scopeService.resolveScope(null, null, null)).thenReturn(opsScope);
        when(scopeService.resolveDateRange(null, null, 0)).thenReturn(TODAY_RANGE);
        when(reportRepository.fetchMachineStatusCounts(1L, null, null)).thenReturn(List.of());
        when(reportRepository.fetchOrderStatusCounts(eq(1L), eq(null), eq(null), any(), any())).thenReturn(List.of());
        when(reportRepository.fetchDispenseStatusCounts(eq(1L), eq(null), eq(null), any(), any())).thenReturn(List.of());
        when(reportRepository.fetchInventorySummary(1L, null, null)).thenReturn(new Object[]{0L, 0L, 0L, 0L, 0L});
        when(reportRepository.fetchRefillNeededSlots(1L, null, null)).thenReturn(List.of());
        when(reportRepository.fetchAlertCounts(1L, null, null)).thenReturn(List.of());
        when(reportRepository.fetchMaintenanceCounts(1L, null, null, null)).thenReturn(List.of());
        when(reportRepository.countActiveMaintenanceAssignedToUser(1L, null, null, 20L)).thenReturn(0L);

        DashboardOverviewResponse overview = dashboardService.getOverview(null, null, null, null, null);
        assertNotNull(overview.machines());
        assertNotNull(overview.orders());
        assertNull(overview.revenue());
        assertNotNull(overview.dispense());
        assertNotNull(overview.inventory());
        assertNotNull(overview.alerts());
        assertNotNull(overview.maintenance());

        assertThrows(AccessDeniedException.class, () -> dashboardService.getRevenue(null, null, null, null, null));
    }

    private ResolvedScope brandAdminScope(Long tenantId) {
        return new ResolvedScope(
                tenantId, null, 10L, false,
                true, true, true, true, true, true, true, false, null);
    }
    @Test
    void machineDashboardForwardsLocationToRepository() {
        ResolvedScope scope = new ResolvedScope(1L, null, 10L, false,
                true, true, true, true, true, true, true, false, 7L);
        when(scopeService.resolveScope(null, null, 7L)).thenReturn(scope);
        when(reportRepository.fetchMachineStatusCounts(1L, null, 7L)).thenReturn(List.of());
        dashboardService.getMachines(null, null, 7L);
        org.mockito.Mockito.verify(reportRepository).fetchMachineStatusCounts(1L, null, 7L);
    }

    @Test
    void overview_technicianGetsMachinesDispenseAndOwnMaintenanceOnly() {
        ResolvedScope tech = new ResolvedScope(1L, null, 30L, false,
                false, false, false, false, false, false, true, true, null);
        when(scopeService.resolveScope(null, null, null)).thenReturn(tech);
        when(scopeService.resolveDateRange(null, null, 0)).thenReturn(TODAY_RANGE);
        when(reportRepository.fetchMachineStatusCounts(1L, null, null)).thenReturn(List.of());
        when(reportRepository.fetchDispenseStatusCounts(eq(1L), eq(null), eq(null), any(), any())).thenReturn(List.of());
        when(reportRepository.fetchMaintenanceCounts(1L, null, null, 30L)).thenReturn(List.of());
        when(reportRepository.countActiveMaintenanceAssignedToUser(1L, null, null, 30L)).thenReturn(0L);
        var overview = dashboardService.getOverview(null, null, null, null, null);
        assertNotNull(overview.machines());
        assertNotNull(overview.dispense());
        assertEquals("OWN_ASSIGNED", overview.maintenance().scope());
        assertNull(overview.orders());
        assertNull(overview.revenue());
        assertNull(overview.inventory());
        assertNull(overview.alerts());
        assertNotNull(dashboardService.getMachines(null, null, null));
        assertNotNull(dashboardService.getDispense(null, null, null, null, null));
        org.mockito.Mockito.verify(reportRepository).fetchMaintenanceCounts(1L, null, null, 30L);
        org.mockito.Mockito.verify(reportRepository, org.mockito.Mockito.times(2)).fetchMachineStatusCounts(1L, null, null);
        org.mockito.Mockito.verify(reportRepository, org.mockito.Mockito.times(2)).fetchDispenseStatusCounts(eq(1L), eq(null), eq(null), any(), any());
        org.mockito.Mockito.verify(reportRepository).countActiveMaintenanceAssignedToUser(1L, null, null, 30L);
        org.mockito.Mockito.verifyNoMoreInteractions(reportRepository);
    }

    @Test
    void overview_inventoryStaffGetsInventoryOnly() {
        ResolvedScope inv = new ResolvedScope(1L, null, 40L, false,
                false, false, false, false, true, false, false, false, null);
        when(scopeService.resolveScope(null, null, null)).thenReturn(inv);
        when(scopeService.resolveDateRange(null, null, 0)).thenReturn(TODAY_RANGE);
        when(reportRepository.fetchInventorySummary(1L, null, null)).thenReturn(new Object[]{0L,0L,0L,0L,0L});
        when(reportRepository.fetchRefillNeededSlots(1L, null, null)).thenReturn(List.of());
        var overview = dashboardService.getOverview(null, null, null, null, null);
        assertNotNull(overview.inventory());
        assertNull(overview.machines());
        assertNull(overview.orders());
        assertNull(overview.revenue());
        assertNull(overview.dispense());
        assertNull(overview.alerts());
        assertNull(overview.maintenance());
        org.mockito.Mockito.verify(reportRepository).fetchInventorySummary(1L, null, null);
        org.mockito.Mockito.verify(reportRepository).fetchRefillNeededSlots(1L, null, null);
        org.mockito.Mockito.verifyNoMoreInteractions(reportRepository);
    }

    @Test
    void overview_adminRolesReceiveAllSections() {
        for (boolean global : new boolean[]{true, false}) {
            Long tenant = global ? null : 1L;
            ResolvedScope admin = new ResolvedScope(tenant, null, 10L, global,
                    true, true, true, true, true, true, true, false, null);
            when(scopeService.resolveScope(null, null, null)).thenReturn(admin);
            when(scopeService.resolveDateRange(null, null, 0)).thenReturn(TODAY_RANGE);
            when(reportRepository.fetchInventorySummary(tenant, null, null)).thenReturn(new Object[]{0L,0L,0L,0L,0L});
            var overview = dashboardService.getOverview(null, null, null, null, null);
            assertNotNull(overview.machines());
            assertNotNull(overview.orders());
            assertNotNull(overview.revenue());
            assertNotNull(overview.dispense());
            assertNotNull(overview.inventory());
            assertNotNull(overview.alerts());
            assertNotNull(overview.maintenance());
        }
    }

}
