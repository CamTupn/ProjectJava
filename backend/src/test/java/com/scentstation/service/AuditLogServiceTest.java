package com.scentstation.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.common.security.CurrentUserService;
import com.scentstation.dto.request.AuditLogFilterRequest;
import com.scentstation.dto.response.AuditLogResponse;
import com.scentstation.entity.AuditAction;
import com.scentstation.entity.AuditLog;
import com.scentstation.entity.Role;
import com.scentstation.entity.Tenant;
import com.scentstation.entity.User;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.AuditLogRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private CurrentUserService currentUserService;

    private AuditLogService auditLogService;

    @BeforeEach
    void setUp() {
        auditLogService = new AuditLogService(auditLogRepository, currentUserService);
    }

    @Test
    void userUpdateRecordsOnlyChangeFlags() {
        var actor = new CurrentUserPrincipal(1L, "admin", null, null, Set.of("PLATFORM_SUPER_ADMIN"));
        when(currentUserService.getCurrentUser()).thenReturn(actor);
        when(auditLogRepository.saveAndFlush(any(AuditLog.class))).thenAnswer(inv -> inv.getArgument(0));
        var log = auditLogService.record(AuditAction.UPDATE_USER, "USER", 55L, 7L, 1L, null,
                Map.of("fullNameChanged", true, "emailChanged", false, "email", "private@example.com"));
        assertTrue(log.getNewValues().contains("\"fullNameChanged\":true"));
        assertFalse(log.getNewValues().contains("private@example.com"));
        assertThrows(IllegalArgumentException.class, () -> auditLogService.record(
                AuditAction.UPDATE_USER, "USER", 55L, 7L, 1L, null, Map.of("emailChanged", "secret")));
    }

    @Test
    void passwordAuditHasNoSnapshot() {
        var actor = new CurrentUserPrincipal(1L, "admin", null, null, Set.of("PLATFORM_SUPER_ADMIN"));
        when(currentUserService.getCurrentUser()).thenReturn(actor);
        when(auditLogRepository.saveAndFlush(any(AuditLog.class))).thenAnswer(inv -> inv.getArgument(0));
        var log = auditLogService.record(AuditAction.RESET_USER_PASSWORD, "USER", 55L, 7L, 1L,
                Map.of("passwordHash", "secret"), Map.of("password", "secret", "status", "ACTIVE"));
        assertNull(log.getOldValues());
        assertNull(log.getNewValues());
    }

    @Test
    void recordUserCreated_usesTargetTenantAndExcludesSecrets() {
        CurrentUserPrincipal superAdmin = new CurrentUserPrincipal(
                1L, "superadmin", null, null, Set.of("PLATFORM_SUPER_ADMIN"));
        when(currentUserService.getCurrentUser()).thenReturn(superAdmin);
        when(auditLogRepository.saveAndFlush(any(AuditLog.class))).thenAnswer(inv -> {
            AuditLog log = inv.getArgument(0);
            ReflectionTestUtils.setField(log, "id", 10L);
            return log;
        });

        Tenant tenantA = new Tenant();
        ReflectionTestUtils.setField(tenantA, "id", 7L);
        Role role = new Role();
        ReflectionTestUtils.setField(role, "id", 3L);
        role.setCode("INVENTORY_STAFF");

        User created = new User();
        ReflectionTestUtils.setField(created, "id", 55L);
        created.setTenant(tenantA);
        created.setUsername("staff_a");
        created.setEmail("staff_a@example.com");
        created.setPasswordHash("$2a$10$secretHashValue");
        created.setStatus("ACTIVE");
        created.setRoles(Set.of(role));

        AuditLog saved = auditLogService.recordUserCreated(created);

        assertEquals(7L, saved.getTenantId());
        assertEquals(1L, saved.getUserId());
        assertEquals("CREATE_USER", saved.getAction());
        assertEquals("USER", saved.getEntityType());
        assertEquals(55L, saved.getEntityId());
        assertNull(saved.getOldValues());
        assertNotNull(saved.getNewValues());
        assertTrue(saved.getNewValues().contains("\"userId\":55"));
        assertTrue(saved.getNewValues().contains("\"status\":\"ACTIVE\""));
        assertTrue(saved.getNewValues().contains("\"roleIds\":[3]"));
        assertFalse(saved.getNewValues().contains("secretHashValue"));
        assertFalse(saved.getNewValues().contains("staff_a@example.com"));
        assertFalse(saved.getNewValues().contains("staff_a"));
    }

    @Test
    void recordUserStatusChanged_recordsOldAndNewStatus() {
        CurrentUserPrincipal brandAdmin = new CurrentUserPrincipal(
                20L, "brandadmin", 2L, "T2", Set.of("BRAND_ADMIN"));
        when(currentUserService.getCurrentUser()).thenReturn(brandAdmin);
        when(auditLogRepository.saveAndFlush(any(AuditLog.class))).thenAnswer(inv -> inv.getArgument(0));

        Tenant tenant2 = new Tenant();
        ReflectionTestUtils.setField(tenant2, "id", 2L);
        User target = new User();
        ReflectionTestUtils.setField(target, "id", 18L);
        target.setTenant(tenant2);
        target.setStatus("LOCKED");

        AuditLog saved = auditLogService.recordUserStatusChanged(target, "ACTIVE", "LOCKED");

        assertEquals(2L, saved.getTenantId());
        assertEquals(20L, saved.getUserId());
        assertEquals("CHANGE_USER_STATUS", saved.getAction());
        assertEquals("USER", saved.getEntityType());
        assertEquals(18L, saved.getEntityId());
        assertTrue(saved.getOldValues().contains("\"status\":\"ACTIVE\""));
        assertTrue(saved.getNewValues().contains("\"status\":\"LOCKED\""));
    }

    @Test
    void recordUserStatusChanged_rejectsNoOpStatus() {
        User target = new User();
        ReflectionTestUtils.setField(target, "id", 18L);

        assertThrows(IllegalArgumentException.class,
                () -> auditLogService.recordUserStatusChanged(target, "ACTIVE", "ACTIVE"));
    }

    @Test
    void recordSlotRefilled_recordsVolumesAndRefillMetadata() {
        CurrentUserPrincipal staff = new CurrentUserPrincipal(
                33L, "inv_staff", 4L, "T4", Set.of("INVENTORY_STAFF"));
        when(currentUserService.getCurrentUser()).thenReturn(staff);
        when(auditLogRepository.saveAndFlush(any(AuditLog.class))).thenAnswer(inv -> inv.getArgument(0));

        AuditLog saved = auditLogService.recordSlotRefilled(
                4L,
                12L,
                88L,
                301L,
                new BigDecimal("10.00"),
                new BigDecimal("25.00"),
                new BigDecimal("15.00")
        );

        assertEquals(4L, saved.getTenantId());
        assertEquals(33L, saved.getUserId());
        assertEquals("REFILL_SLOT", saved.getAction());
        assertEquals("MACHINE_SLOT", saved.getEntityType());
        assertEquals(88L, saved.getEntityId());
        assertTrue(saved.getOldValues().contains("10.00"));
        assertTrue(saved.getNewValues().contains("25.00"));
        assertTrue(saved.getNewValues().contains("15.00"));
        assertTrue(saved.getNewValues().contains("\"machineId\":12"));
        assertTrue(saved.getNewValues().contains("\"refillId\":301"));
    }

    @Test
    void record_stripsForbiddenAndNonWhitelistedKeys() {
        when(currentUserService.getCurrentUser()).thenReturn(new CurrentUserPrincipal(
                5L, "brand", 1L, "T1", Set.of("BRAND_ADMIN")));
        when(auditLogRepository.saveAndFlush(any(AuditLog.class))).thenAnswer(inv -> inv.getArgument(0));

        Map<String, Object> tainted = new LinkedHashMap<>();
        tainted.put("status", "INACTIVE");
        tainted.put("password", "Plaintext123!");
        tainted.put("passwordHash", "$2a$10$hash");
        tainted.put("jwt", "eyJhbGciOiJIUzI1NiJ9.xxx");
        tainted.put("apiSecret", "top-secret");
        tainted.put("authorization", "Bearer abc");
        tainted.put("rawBody", "{anything}");
        tainted.put("email", "user@example.com");

        AuditLog saved = auditLogService.record(
                AuditAction.CHANGE_USER_STATUS,
                "USER",
                18L,
                1L,
                5L,
                Map.of("status", "ACTIVE", "token", "secret-token"),
                tainted
        );

        assertTrue(saved.getOldValues().contains("\"status\":\"ACTIVE\""));
        assertFalse(saved.getOldValues().contains("secret-token"));
        assertTrue(saved.getNewValues().contains("\"status\":\"INACTIVE\""));
        assertFalse(saved.getNewValues().contains("Plaintext123"));
        assertFalse(saved.getNewValues().contains("$2a$10$hash"));
        assertFalse(saved.getNewValues().contains("eyJhbGci"));
        assertFalse(saved.getNewValues().contains("top-secret"));
        assertFalse(saved.getNewValues().contains("Bearer"));
        assertFalse(saved.getNewValues().contains("rawBody"));
        assertFalse(saved.getNewValues().contains("user@example.com"));
    }

    @Test
    void getAuditLogs_superAdminCanQueryGlobalAndTenantFilterWithDefaultSort() {
        CurrentUserPrincipal superAdmin = new CurrentUserPrincipal(
                1L, "super", null, null, Set.of("PLATFORM_SUPER_ADMIN"));
        when(currentUserService.getCurrentUser()).thenReturn(superAdmin);

        AuditLog globalLog = new AuditLog();
        ReflectionTestUtils.setField(globalLog, "id", 101L);
        globalLog.setTenantId(null);
        globalLog.setUserId(1L);
        globalLog.setAction("CHANGE_USER_STATUS");
        globalLog.setEntityType("USER");
        globalLog.setEntityId(18L);
        globalLog.setOldValues("{\"status\":\"ACTIVE\"}");
        globalLog.setNewValues("{\"status\":\"INACTIVE\"}");
        ReflectionTestUtils.setField(globalLog, "createdAt", LocalDateTime.of(2026, 12, 6, 1, 0, 0));

        when(auditLogRepository.search(any(), any(), any(), any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(globalLog)));

        LocalDateTime from = LocalDateTime.of(2026, 12, 6, 0, 0, 0);
        LocalDateTime to = LocalDateTime.of(2026, 12, 7, 0, 0, 0);
        AuditLogFilterRequest filter = new AuditLogFilterRequest(
                null, 1L, "change_user_status", "user", 18L, from, to, 0, 20, null);

        Page<AuditLogResponse> result = auditLogService.getAuditLogs(filter);

        assertEquals(1, result.getTotalElements());
        AuditLogResponse item = result.getContent().get(0);
        assertEquals(101L, item.id());
        assertNull(item.tenantId());
        assertEquals("ACTIVE", item.oldValues().get("status"));
        assertEquals("INACTIVE", item.newValues().get("status"));

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(auditLogRepository).search(
                eq(null), eq(1L), eq("CHANGE_USER_STATUS"), eq("USER"), eq(18L),
                eq(from), eq(to), pageableCaptor.capture());

        Pageable usedPageable = pageableCaptor.getValue();
        assertEquals(0, usedPageable.getPageNumber());
        assertEquals(20, usedPageable.getPageSize());
        assertEquals(Sort.Direction.DESC, usedPageable.getSort().getOrderFor("createdAt").getDirection());
        assertEquals(Sort.Direction.DESC, usedPageable.getSort().getOrderFor("id").getDirection());
    }

    @Test
    void getAuditLogs_brandAdminForcedToOwnTenantAndBlockedFromCrossTenantFilter() {
        CurrentUserPrincipal brandAdmin = new CurrentUserPrincipal(
                20L, "brand2", 2L, "T2", Set.of("BRAND_ADMIN"));
        when(currentUserService.getCurrentUser()).thenReturn(brandAdmin);

        assertThrows(AccessDeniedException.class, () -> auditLogService.getAuditLogs(
                new AuditLogFilterRequest(99L, null, null, null, null, null, null, 0, 20, null)));

        when(auditLogRepository.search(eq(2L), any(), any(), any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(Page.empty());

        Page<AuditLogResponse> empty = auditLogService.getAuditLogs(
                new AuditLogFilterRequest(null, null, null, null, null, null, null, 0, 20, null));
        assertTrue(empty.isEmpty());
    }

    @Test
    void getAuditLogs_rejectsInvalidFilterParameters() {
        CurrentUserPrincipal superAdmin = new CurrentUserPrincipal(
                1L, "super", null, null, Set.of("PLATFORM_SUPER_ADMIN"));
        when(currentUserService.getCurrentUser()).thenReturn(superAdmin);

        assertThrows(IllegalArgumentException.class, () -> auditLogService.getAuditLogs(
                new AuditLogFilterRequest(null, null, "UNKNOWN_ACTION", null, null, null, null, 0, 20, null)));

        LocalDateTime time = LocalDateTime.of(2026, 12, 6, 1, 0, 0);
        assertThrows(IllegalArgumentException.class, () -> auditLogService.getAuditLogs(
                new AuditLogFilterRequest(null, null, null, null, null, time, time, 0, 20, null)));

        assertThrows(IllegalArgumentException.class, () -> auditLogService.getAuditLogs(
                new AuditLogFilterRequest(null, null, null, null, null, null, null, 0, 101, null)));

        assertThrows(IllegalArgumentException.class, () -> auditLogService.getAuditLogs(
                new AuditLogFilterRequest(null, null, null, null, null, null, null, 0, 20, "passwordHash,desc")));
    }

    @Test
    void getAuditLogById_deniesBrandAdminOnGlobalOrCrossTenantLog() {
        CurrentUserPrincipal brandAdmin = new CurrentUserPrincipal(
                20L, "brand2", 2L, "T2", Set.of("BRAND_ADMIN"));
        when(currentUserService.getCurrentUser()).thenReturn(brandAdmin);

        AuditLog globalLog = new AuditLog();
        ReflectionTestUtils.setField(globalLog, "id", 5L);
        globalLog.setTenantId(null);
        when(auditLogRepository.findById(5L)).thenReturn(Optional.of(globalLog));

        assertThrows(AccessDeniedException.class, () -> auditLogService.getAuditLogById(5L));

        AuditLog tenant1Log = new AuditLog();
        ReflectionTestUtils.setField(tenant1Log, "id", 6L);
        tenant1Log.setTenantId(1L);
        when(auditLogRepository.findById(6L)).thenReturn(Optional.of(tenant1Log));

        assertThrows(AccessDeniedException.class, () -> auditLogService.getAuditLogById(6L));
    }

    @Test
    void getAuditLogById_deniesNonAuditRolesAndReturnsNotFoundWhenMissing() {
        CurrentUserPrincipal opsManager = new CurrentUserPrincipal(
                30L, "ops", 1L, "T1", Set.of("OPERATIONS_MANAGER"));
        when(currentUserService.getCurrentUser()).thenReturn(opsManager);

        assertThrows(AccessDeniedException.class, () -> auditLogService.getAuditLogById(1L));

        CurrentUserPrincipal superAdmin = new CurrentUserPrincipal(
                1L, "super", null, null, Set.of("PLATFORM_SUPER_ADMIN"));
        when(currentUserService.getCurrentUser()).thenReturn(superAdmin);
        when(auditLogRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> auditLogService.getAuditLogById(999L));
    }
    @Test
    void record_rejectsForgedActorAndForeignTenant() {
        when(currentUserService.getCurrentUser()).thenReturn(new CurrentUserPrincipal(
                5L, "brand", 1L, "T1", Set.of("BRAND_ADMIN")));
        assertThrows(AccessDeniedException.class, () -> auditLogService.record(
                AuditAction.CHANGE_USER_STATUS, "USER", 18L, 1L, 999L,
                Map.of("status", "ACTIVE"), Map.of("status", "LOCKED")));
        assertThrows(AccessDeniedException.class, () -> auditLogService.record(
                AuditAction.CHANGE_USER_STATUS, "USER", 18L, 2L, 5L,
                Map.of("status", "ACTIVE"), Map.of("status", "LOCKED")));
        org.mockito.Mockito.verifyNoInteractions(auditLogRepository);
    }

    @Test
    void record_rejectsSecretsDisguisedAsAllowedFields() {
        when(currentUserService.getCurrentUser()).thenReturn(new CurrentUserPrincipal(
                5L, "brand", 1L, "T1", Set.of("BRAND_ADMIN")));
        assertThrows(IllegalArgumentException.class, () -> auditLogService.record(
                AuditAction.CHANGE_USER_STATUS, "USER", 18L, 1L, 5L,
                null, Map.of("status", "not-a-valid-status-secret")));
        assertThrows(IllegalArgumentException.class, () -> auditLogService.record(
                AuditAction.CREATE_USER, "USER", 18L, 1L, 5L,
                null, Map.of("roleIds", List.of("secret-token"))));
        org.mockito.Mockito.verifyNoInteractions(auditLogRepository);
    }

    @Test
    void getAuditLogById_filtersLegacySnapshotKeysAndValues() {
        when(currentUserService.getCurrentUser()).thenReturn(new CurrentUserPrincipal(
                1L, "super", null, null, Set.of("PLATFORM_SUPER_ADMIN")));
        AuditLog log = new AuditLog();
        log.setAction("CHANGE_USER_STATUS");
        log.setEntityType("USER");
        log.setOldValues("{\"status\":\"ACTIVE\",\"password\":\"secret\"}");
        log.setNewValues("{\"status\":\"secret-token\"}");
        when(auditLogRepository.findById(1L)).thenReturn(Optional.of(log));
        AuditLogResponse response = auditLogService.getAuditLogById(1L);
        assertEquals(Map.of("status", "ACTIVE"), response.oldValues());
        assertNull(response.newValues());
    }

    @Test
    void reconciliationAuditKeepsStructuredEvidenceAndDropsUnapprovedFields() {
        when(currentUserService.getCurrentUser()).thenReturn(new CurrentUserPrincipal(
                1L, "admin", 7L, "tenant", Set.of("BRAND_ADMIN")));
        when(auditLogRepository.saveAndFlush(any(AuditLog.class))).thenAnswer(inv -> inv.getArgument(0));
        var log = auditLogService.record(AuditAction.RECONCILE_DISPENSE,
                AuditAction.ENTITY_DISPENSE_COMMAND, 55L, 7L, 1L,
                Map.of("commandStatus", "UNCERTAIN"),
                Map.of("commandStatus", "SUCCESS", "executionStatus", "SUCCESS",
                        "actualVolumeMl", new BigDecimal("0.150"), "reasonCode", "DEVICE_RESULT_VERIFIED",
                        "evidenceType", "DEVICE_EVENT", "evidenceId", 42L, "password", "secret"));
        assertTrue(log.getOldValues().contains("UNCERTAIN"));
        assertTrue(log.getNewValues().contains("DEVICE_RESULT_VERIFIED"));
        assertTrue(log.getNewValues().contains("evidenceId"));
        assertFalse(log.getNewValues().contains("secret"));
        assertEquals(7L, log.getTenantId());
        assertEquals(1L, log.getUserId());
    }

    @Test
    void reconciliationAuditRejectsInvalidStatusAndNegativeVolume() {
        when(currentUserService.getCurrentUser()).thenReturn(new CurrentUserPrincipal(
                1L, "admin", 7L, "tenant", Set.of("BRAND_ADMIN")));
        assertThrows(IllegalArgumentException.class, () -> auditLogService.record(
                AuditAction.RECONCILE_ORDER, AuditAction.ENTITY_ORDER, 55L, 7L, 1L,
                Map.of("orderStatus", "REVIEW"), Map.of("orderStatus", "COMPLETED")));
        assertThrows(IllegalArgumentException.class, () -> auditLogService.record(
                AuditAction.RECONCILE_DISPENSE, AuditAction.ENTITY_DISPENSE_COMMAND, 55L, 7L, 1L,
                null, Map.of("actualVolumeMl", -1)));
        org.mockito.Mockito.verifyNoInteractions(auditLogRepository);
    }

    @Test
    void reconciliationAuditRejectsCrossTenantAndForgedActor() {
        when(currentUserService.getCurrentUser()).thenReturn(new CurrentUserPrincipal(
                1L, "admin", 7L, "tenant", Set.of("BRAND_ADMIN")));
        assertThrows(AccessDeniedException.class, () -> auditLogService.record(
                AuditAction.RECONCILE_ORDER, AuditAction.ENTITY_ORDER, 55L, 8L, 1L, null, null));
        assertThrows(AccessDeniedException.class, () -> auditLogService.record(
                AuditAction.RECONCILE_ORDER, AuditAction.ENTITY_ORDER, 55L, 7L, 2L, null, null));
        org.mockito.Mockito.verifyNoInteractions(auditLogRepository);
    }

}
