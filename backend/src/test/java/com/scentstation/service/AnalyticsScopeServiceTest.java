package com.scentstation.service;

import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.common.security.CurrentUserService;
import com.scentstation.config.TimeConfig;
import com.scentstation.entity.Machine;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.MachineRepository;
import com.scentstation.repository.TenantRepository;
import com.scentstation.service.AnalyticsScopeService.DateRange;
import com.scentstation.service.AnalyticsScopeService.ResolvedScope;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsScopeServiceTest {

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private MachineRepository machineRepository;

    private AnalyticsScopeService scopeService;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(
                Instant.parse("2026-12-08T03:00:00Z"),
                TimeConfig.BUSINESS_ZONE);
        scopeService = new AnalyticsScopeService(
                currentUserService, tenantRepository, machineRepository, fixedClock);
    }

    @Test
    void superAdmin_globalAndTenantFilter_allowed() {
        when(currentUserService.getCurrentUser())
                .thenReturn(new CurrentUserPrincipal(1L, "superadmin", null, "super@scent.io", Set.of("PLATFORM_SUPER_ADMIN")));
        when(tenantRepository.existsById(2L)).thenReturn(true);

        ResolvedScope global = scopeService.resolveScope(null, null);
        assertTrue(global.platformSuperAdmin());
        assertNull(global.tenantId());
        assertTrue(global.canViewFinancial());

        ResolvedScope scoped = scopeService.resolveScope(2L, null);
        assertEquals(2L, scoped.tenantId());
    }

    @Test
    void superAdmin_nonExistentTenant_throwsNotFound() {
        when(currentUserService.getCurrentUser())
                .thenReturn(new CurrentUserPrincipal(1L, "superadmin", null, "super@scent.io", Set.of("PLATFORM_SUPER_ADMIN")));
        when(tenantRepository.existsById(99L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> scopeService.resolveScope(99L, null));
    }

    @Test
    void brandAdmin_crossTenantRejected_andOwnMachineVerified() {
        when(currentUserService.getCurrentUser())
                .thenReturn(new CurrentUserPrincipal(10L, "brand1", 1L, "brand1@scent.io", Set.of("BRAND_ADMIN")));

        assertThrows(AccessDeniedException.class, () -> scopeService.resolveScope(2L, null));

        Machine otherMachine = new Machine();
        otherMachine.setId(55L);
        otherMachine.setTenantId(2L);
        when(machineRepository.findById(55L)).thenReturn(Optional.of(otherMachine));

        assertThrows(AccessDeniedException.class, () -> scopeService.resolveScope(null, 55L));

        Machine ownMachine = new Machine();
        ownMachine.setId(11L);
        ownMachine.setTenantId(1L);
        when(machineRepository.findById(11L)).thenReturn(Optional.of(ownMachine));

        ResolvedScope scope = scopeService.resolveScope(1L, 11L);
        assertEquals(1L, scope.tenantId());
        assertEquals(11L, scope.machineId());
        assertTrue(scope.canViewFinancial());
    }

    @Test
    void operationsManager_noFinancialAccess() {
        when(currentUserService.getCurrentUser())
                .thenReturn(new CurrentUserPrincipal(20L, "ops1", 1L, "ops1@scent.io", Set.of("OPERATIONS_MANAGER")));

        ResolvedScope scope = scopeService.resolveScope(null, null);
        assertTrue(scope.canViewMachines());
        assertTrue(scope.canViewOrders());
        assertTrue(scope.canViewDispense());
        assertTrue(scope.canViewInventory());
        assertTrue(scope.canViewAlerts());
        assertTrue(scope.canViewMaintenance());
        assertFalse(scope.canViewFinancial());
    }

    @Test
    void technician_onlyOwnMaintenance() {
        when(currentUserService.getCurrentUser())
                .thenReturn(new CurrentUserPrincipal(30L, "tech1", 1L, "tech1@scent.io", Set.of("TECHNICIAN")));

        ResolvedScope scope = scopeService.resolveScope(null, null);
        assertTrue(scope.canViewMaintenance());
        assertTrue(scope.maintenanceOwnOnly());
        assertFalse(scope.canViewMachines());
        assertFalse(scope.canViewOrders());
        assertFalse(scope.canViewFinancial());
        assertFalse(scope.canViewInventory());
    }

    @Test
    void inventoryStaff_onlyInventory() {
        when(currentUserService.getCurrentUser())
                .thenReturn(new CurrentUserPrincipal(40L, "inv1", 1L, "inv1@scent.io", Set.of("INVENTORY_STAFF")));

        ResolvedScope scope = scopeService.resolveScope(null, null);
        assertTrue(scope.canViewInventory());
        assertFalse(scope.canViewFinancial());
        assertFalse(scope.canViewMachines());
        assertFalse(scope.canViewMaintenance());
    }

    @Test
    void resolveDateRange_convertsHoChiMinhHalfOpenToUtc() {
        DateRange range = scopeService.resolveDateRange(
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 6),
                29);

        assertEquals(LocalDateTime.of(2026, 11, 30, 17, 0), range.startUtc());
        assertEquals(LocalDateTime.of(2026, 12, 6, 17, 0), range.endUtc());
    }

    @Test
    void resolveDateRange_validatesInvalidRanges() {
        assertThrows(IllegalArgumentException.class,
                () -> scopeService.resolveDateRange(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 1), 0));
        assertThrows(IllegalArgumentException.class,
                () -> scopeService.resolveDateRange(LocalDate.of(2026, 12, 1), null, 0));
        assertThrows(IllegalArgumentException.class,
                () -> scopeService.resolveDateRange(LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 5), 0));
    }
}
