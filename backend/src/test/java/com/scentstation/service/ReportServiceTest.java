package com.scentstation.service;

import com.scentstation.dto.request.ReportGroupBy;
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
class ReportServiceTest {

    @Mock
    private AnalyticsScopeService scopeService;

    @Mock
    private DashboardReportRepository reportRepository;

    private ReportService reportService;

    private static final DateRange RANGE = new DateRange(
            LocalDate.of(2026, 12, 1),
            LocalDate.of(2026, 12, 6),
            LocalDateTime.of(2026, 11, 30, 17, 0),
            LocalDateTime.of(2026, 12, 6, 17, 0)
    );

    @BeforeEach
    void setUp() {
        reportService = new ReportService(scopeService, reportRepository);
    }

    @Test
    void revenueReport_dayBucketsAndEmptyResult() {
        ResolvedScope scope = new ResolvedScope(
                1L, 1L, 10L, false, true, true, true, true, true, true, true, false);
        when(scopeService.resolveScope(null, 1L)).thenReturn(scope);
        when(scopeService.resolveDateRange(RANGE.from(), RANGE.to(), 29)).thenReturn(RANGE);
        when(reportRepository.fetchRevenueTimeSeries(eq(1L), eq(1L), any(), any(), eq(ReportGroupBy.DAY)))
                .thenReturn(List.of(
                        new Object[]{"2026-12-01", "VND", 50L, new BigDecimal("250000")},
                        new Object[]{"2026-12-02", "VND", 60L, new BigDecimal("300000")}
                ));

        RevenueReportResponse res = reportService.getRevenueReport(
                RANGE.from(), RANGE.to(), ReportGroupBy.DAY, 1L, null);

        assertEquals(110L, res.successfulPaymentCount());
        assertEquals(new BigDecimal("550000"), res.successfulPaymentAmount());
        assertEquals(2, res.items().size());

        when(reportRepository.fetchRevenueTimeSeries(eq(1L), eq(1L), any(), any(), eq(ReportGroupBy.MONTH)))
                .thenReturn(List.of());
        RevenueReportResponse empty = reportService.getRevenueReport(
                RANGE.from(), RANGE.to(), ReportGroupBy.MONTH, 1L, null);
        assertEquals(0L, empty.successfulPaymentCount());
        assertEquals(BigDecimal.ZERO, empty.successfulPaymentAmount());
        assertTrue(empty.items().isEmpty());
    }

    @Test
    void machinePerformance_hidesFinancialFieldsForOpsManager() {
        ResolvedScope opsScope = new ResolvedScope(
                1L, null, 20L, false, true, true, false, true, true, true, true, false);
        when(scopeService.resolveScope(null, null)).thenReturn(opsScope);
        when(scopeService.resolveDateRange(RANGE.from(), RANGE.to(), 29)).thenReturn(RANGE);
        when(reportRepository.countMachines(1L, null)).thenReturn(1L);
        when(reportRepository.fetchMachinePage(1L, null, 0, 20, "id", "ASC")).thenReturn(List.<Object[]>of(
                new Object[]{10L, "M-010", 1L, "ONLINE", "ACTIVE"}
        ));
        when(reportRepository.fetchOrderCountsByMachine(eq(List.of(10L)), any(), any()))
                .thenReturn(List.<Object[]>of(new Object[]{10L, 12L}));
        when(reportRepository.fetchDispenseCountsByMachine(eq(List.of(10L)), any(), any()))
                .thenReturn(List.<Object[]>of(new Object[]{10L, "SUCCESS", 10L}, new Object[]{10L, "FAILED", 2L}));
        when(reportRepository.fetchPeriodAlertCountsByMachine(eq(List.of(10L)), any(), any()))
                .thenReturn(List.<Object[]>of(new Object[]{10L, 3L}));
        when(reportRepository.fetchOpenAlertCountsByMachine(List.of(10L)))
                .thenReturn(List.<Object[]>of(new Object[]{10L, 1L}));

        PageResponse<MachinePerformanceItemResponse> page = reportService.getMachinePerformanceReport(
                RANGE.from(), RANGE.to(), null, null, 0, 20, "id", "ASC");

        assertEquals(1, page.items().size());
        MachinePerformanceItemResponse item = page.items().get(0);
        assertEquals(12L, item.orderCount());
        assertNull(item.successfulPaymentCount());
        assertNull(item.successfulPaymentAmount());
        assertNull(item.currency());
        assertEquals(new BigDecimal("83.33"), item.dispenseSuccessRate());
        assertEquals(3L, item.alertCount());
        assertEquals(1L, item.openAlertCount());
    }

    @Test
    void tenantReport_onlySuperAdminAllowed() {
        ResolvedScope brandScope = new ResolvedScope(
                1L, null, 10L, false, true, true, true, true, true, true, true, false);
        when(scopeService.resolveScope(null, null)).thenReturn(brandScope);

        assertThrows(AccessDeniedException.class,
                () -> reportService.getTenantReport(RANGE.from(), RANGE.to(), null, 0, 20));
    }

    @Test
    void tenantReport_superAdminGetsIndependentAggregations() {
        ResolvedScope superScope = new ResolvedScope(
                null, null, 1L, true, true, true, true, true, true, true, true, false);
        when(scopeService.resolveScope(null, null)).thenReturn(superScope);
        when(scopeService.resolveDateRange(RANGE.from(), RANGE.to(), 29)).thenReturn(RANGE);
        when(reportRepository.countTenants(null)).thenReturn(1L);
        when(reportRepository.fetchTenantPage(null, 0, 20)).thenReturn(List.<Object[]>of(
                new Object[]{1L, "SCENT_A", "Scent Brand A", "ACTIVE"}
        ));
        when(reportRepository.fetchMachineTotalsByTenant(List.of(1L)))
                .thenReturn(List.<Object[]>of(new Object[]{1L, 5L, 4L}));
        when(reportRepository.fetchOrderCountsByTenant(eq(List.of(1L)), any(), any()))
                .thenReturn(List.<Object[]>of(new Object[]{1L, 30L}));
        when(reportRepository.fetchPaymentTotalsByTenant(eq(List.of(1L)), any(), any()))
                .thenReturn(List.<Object[]>of(new Object[]{1L, "VND", 28L, new BigDecimal("1400000")}));

        PageResponse<TenantReportItemResponse> page = reportService.getTenantReport(
                RANGE.from(), RANGE.to(), null, 0, 20);

        assertEquals(1, page.items().size());
        TenantReportItemResponse t = page.items().get(0);
        assertEquals(5L, t.machineTotal());
        assertEquals(4L, t.machineOnline());
        assertEquals(30L, t.orderCount());
        assertEquals(28L, t.successfulPaymentCount());
        assertEquals(new BigDecimal("1400000"), t.successfulPaymentAmount());
    }
}
