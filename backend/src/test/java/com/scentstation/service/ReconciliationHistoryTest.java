package com.scentstation.service;

import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.common.security.CurrentUserService;
import com.scentstation.repository.AuditLogRepository;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReconciliationHistoryTest {
    private final AuditLogRepository repo = mock(AuditLogRepository.class);
    private final CurrentUserService users = mock(CurrentUserService.class);
    private final AuditLogService service = new AuditLogService(repo, users);
    private void role(String role, Long tenant) {
        when(users.getCurrentUser()).thenReturn(new CurrentUserPrincipal(1L,"test",tenant,"TEST",Set.of(role)));
    }
    @Test void operationsIsTenantScopedAndCannotReadGeneralAuditLog() {
        role("OPERATIONS_MANAGER",7L);
        when(repo.search(eq(7L),isNull(),eq("RECONCILE_ORDER"),eq("ORDER"),eq(10L),isNull(),isNull(),any(Pageable.class))).thenReturn(Page.empty());
        assertTrue(service.getReconciliationHistory("ORDER",10L,0,20).isEmpty());
        verify(repo).search(eq(7L),isNull(),eq("RECONCILE_ORDER"),eq("ORDER"),eq(10L),isNull(),isNull(),any(Pageable.class));
        assertThrows(AccessDeniedException.class,()->service.getAuditLogs(null));
    }
    @Test void technicianOnlyReadsSingleDispenseHistory() {
        role("TECHNICIAN",7L);
        assertThrows(AccessDeniedException.class,()->service.getReconciliationHistory("ORDER",10L,0,20));
        assertThrows(AccessDeniedException.class,()->service.getReconciliationHistory("DISPENSE_COMMAND",null,0,20));
        verifyNoInteractions(repo);
        when(repo.search(eq(7L),isNull(),eq("RECONCILE_DISPENSE"),eq("DISPENSE_COMMAND"),eq(20L),isNull(),isNull(),any(Pageable.class))).thenReturn(Page.empty());
        assertTrue(service.getReconciliationHistory("DISPENSE_COMMAND",20L,0,20).isEmpty());
    }
    @Test void missingTenantFailsClosed() {
        role("BRAND_ADMIN",null);
        assertThrows(AccessDeniedException.class,()->service.getReconciliationHistory("ORDER",null,0,20));
        verifyNoInteractions(repo);
    }
    @Test void inventoryCannotReadHistory() {
        role("INVENTORY_STAFF",7L);
        assertThrows(AccessDeniedException.class,()->service.getReconciliationHistory("DISPENSE_COMMAND",20L,0,20));
        verifyNoInteractions(repo);
    }
    @Test void invalidTypeCannotExposeGeneralAudit() {
        role("PLATFORM_SUPER_ADMIN",null);
        assertThrows(IllegalArgumentException.class,()->service.getReconciliationHistory("USER",null,0,20));
        verifyNoInteractions(repo);
    }
}
