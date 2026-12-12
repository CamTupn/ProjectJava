package com.scentstation.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.dto.request.AuditLogFilterRequest;
import com.scentstation.dto.request.CreateRefillRequest;
import com.scentstation.dto.request.CreateUserRequest;
import com.scentstation.dto.response.AuditLogResponse;
import com.scentstation.dto.response.RefillResponse;
import com.scentstation.dto.response.UserResponse;
import com.scentstation.entity.AuditAction;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.repository.AuditLogRepository;
import com.scentstation.service.AuditLogService;
import com.scentstation.service.RefillService;
import com.scentstation.service.UserService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Integration tests verifying real MySQL audit_logs JSON mapping,
 * transaction rollback consistency, and tenant isolation (TASK-039B).
 */
@SpringBootTest
@ActiveProfiles("integration")
@EnabledIfEnvironmentVariable(named = "RUN_INTEGRATION_TESTS", matches = "true")
class AuditLogIntegrationTest extends com.scentstation.integration.ContainerDatabaseSupport {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private UserService userService;

    @Autowired
    private RefillService refillService;

    @Autowired
    private AuditLogService auditLogService;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private long tenantAId;
    private long tenantBId;
    private long superAdminId;
    private long brandAdminAId;
    private long inventoryStaffAId;
    private long productId;
    private long machineId;
    private long slotId;

    @BeforeEach
    void setUpFixture() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        tenantAId = insert("tenants", "name", "Audit A " + suffix, "code", "ADA" + suffix, "status", "ACTIVE");
        tenantBId = insert("tenants", "name", "Audit B " + suffix, "code", "ADB" + suffix, "status", "ACTIVE");

        superAdminId = insertUser(null, "audit_super_" + suffix, "PLATFORM_SUPER_ADMIN");
        brandAdminAId = insertUser(tenantAId, "audit_ba_" + suffix, "BRAND_ADMIN");
        inventoryStaffAId = insertUser(tenantAId, "audit_inv_" + suffix, "INVENTORY_STAFF");

        productId = insert("products",
                "tenant_id", tenantAId,
                "sku", "ASKU" + suffix,
                "name", "Audit Perfume",
                "price", new BigDecimal("10000.00"),
                "volume_per_spray_ml", new BigDecimal("1.00"),
                "status", "ACTIVE");

        machineId = insert("machines",
                "tenant_id", tenantAId,
                "machine_code", "AM" + suffix,
                "serial_number", "AS" + suffix,
                "device_identity", "AD" + suffix,
                "connection_status", "ONLINE",
                "operational_status", "ACTIVE");

        slotId = insert("machine_slots",
                "machine_id", machineId,
                "slot_number", 1,
                "product_id", productId,
                "capacity_ml", new BigDecimal("50.00"),
                "current_volume_ml", new BigDecimal("20.00"),
                "low_stock_threshold_ml", new BigDecimal("5.00"),
                "status", "AVAILABLE");
    }

    @AfterEach
    void cleanUp() {
        SecurityContextHolder.clearContext();
        jdbc.update("DELETE FROM audit_logs WHERE tenant_id IN (?, ?) OR user_id IN (?, ?, ?)",
                tenantAId, tenantBId, superAdminId, brandAdminAId, inventoryStaffAId);
        jdbc.update("DELETE FROM inventory_transactions WHERE slot_id = ?", slotId);
        jdbc.update("DELETE FROM refills WHERE slot_id = ?", slotId);
        jdbc.update("DELETE FROM machine_slots WHERE id = ?", slotId);
        jdbc.update("DELETE FROM machines WHERE id = ?", machineId);
        jdbc.update("DELETE FROM products WHERE id = ?", productId);
        jdbc.update("DELETE FROM user_roles WHERE user_id IN (SELECT id FROM users WHERE tenant_id IN (?, ?) OR id = ?)",
                tenantAId, tenantBId, superAdminId);
        jdbc.update("DELETE FROM users WHERE tenant_id IN (?, ?) OR id = ?", tenantAId, tenantBId, superAdminId);
        jdbc.update("DELETE FROM tenants WHERE id IN (?, ?)", tenantAId, tenantBId);
    }

    @Test
    void createUserAndStatusChangePersistAuditLogsWithWhitelistedJsonAndNoOpGuard() {
        authenticate(superAdminId, null, "PLATFORM_SUPER_ADMIN");

        CreateUserRequest req = new CreateUserRequest();
        req.setTenantId(tenantAId);
        req.setUsername("audit_created_" + UUID.randomUUID().toString().substring(0, 8));
        req.setEmail("created_" + UUID.randomUUID().toString().substring(0, 8) + "@example.com");
        req.setFullName("Audit Target User");
        req.setPassword("SecretPass123!");
        req.setRoleCode("TECHNICIAN");

        UserResponse created = userService.createUser(req);

        authenticate(brandAdminAId, tenantAId, "BRAND_ADMIN");
        userService.updateUserStatus(created.getId(), "LOCKED");
        // No-op repeat must not create duplicate audit row
        userService.updateUserStatus(created.getId(), "LOCKED");

        Page<AuditLogResponse> createLogs = auditLogService.getAuditLogs(
                new AuditLogFilterRequest(null, null, "CREATE_USER", "USER", created.getId(), null, null, 0, 20, null));
        assertEquals(1, createLogs.getTotalElements());
        AuditLogResponse createLog = createLogs.getContent().get(0);
        assertEquals(tenantAId, createLog.tenantId());
        assertEquals(superAdminId, createLog.actorUserId());
        assertNull(createLog.oldValues());
        assertEquals(created.getId().intValue(), ((Number) createLog.newValues().get("userId")).intValue());
        assertFalse(createLog.newValues().containsKey("passwordHash"));
        assertFalse(createLog.newValues().containsKey("email"));

        Page<AuditLogResponse> statusLogs = auditLogService.getAuditLogs(
                new AuditLogFilterRequest(null, null, "CHANGE_USER_STATUS", "USER", created.getId(), null, null, 0, 20, null));
        assertEquals(1, statusLogs.getTotalElements());
        AuditLogResponse statusLog = statusLogs.getContent().get(0);
        assertEquals(brandAdminAId, statusLog.actorUserId());
        assertEquals("ACTIVE", statusLog.oldValues().get("status"));
        assertEquals("LOCKED", statusLog.newValues().get("status"));
    }

    @Test
    void refillCreatesAuditLogAndFailedRefillLeavesNoAuditLog() {
        authenticate(inventoryStaffAId, tenantAId, "INVENTORY_STAFF");

        CreateRefillRequest valid = new CreateRefillRequest();
        valid.setSlotId(slotId);
        valid.setVolumeMl(new BigDecimal("10.00"));
        RefillResponse refill1 = refillService.createRefill(valid);

        // Two valid refills of identical volume must each produce an audit log
        RefillResponse refill2 = refillService.createRefill(valid);

        // Exceeding capacity (40 + 20 > 50) must roll back without audit log
        CreateRefillRequest overflow = new CreateRefillRequest();
        overflow.setSlotId(slotId);
        overflow.setVolumeMl(new BigDecimal("20.00"));
        assertThrows(ResourceConflictException.class, () -> refillService.createRefill(overflow));

        authenticate(brandAdminAId, tenantAId, "BRAND_ADMIN");
        Page<AuditLogResponse> refillLogs = auditLogService.getAuditLogs(
                new AuditLogFilterRequest(null, null, "REFILL_SLOT", "MACHINE_SLOT", slotId, null, null, 0, 20, null));

        assertEquals(2, refillLogs.getTotalElements());
        AuditLogResponse latest = refillLogs.getContent().get(0);
        assertEquals(refill2.id().intValue(), ((Number) latest.newValues().get("refillId")).intValue());
        assertNotNull(refill1.id());
    }

    @Test
    void globalAuditLogIsVisibleToSuperAdminAndBlockedForBrandAdmin() {
        authenticate(superAdminId, null, "PLATFORM_SUPER_ADMIN");
        var globalEntry = auditLogService.record(
                AuditAction.CHANGE_USER_STATUS,
                "USER",
                superAdminId,
                null,
                superAdminId,
                Map.of("status", "ACTIVE"),
                Map.of("status", "LOCKED")
        );

        Page<AuditLogResponse> superLogs = auditLogService.getAuditLogs(
                new AuditLogFilterRequest(null, superAdminId, "CHANGE_USER_STATUS", "USER", superAdminId, null, null, 0, 20, null));
        assertTrue(superLogs.getContent().stream().anyMatch(l -> l.id().equals(globalEntry.getId())));

        authenticate(brandAdminAId, tenantAId, "BRAND_ADMIN");
        Page<AuditLogResponse> brandLogs = auditLogService.getAuditLogs(
                new AuditLogFilterRequest(null, null, null, null, null, null, null, 0, 20, null));
        assertFalse(brandLogs.getContent().stream().anyMatch(l -> l.id().equals(globalEntry.getId())));

        assertThrows(AccessDeniedException.class, () -> auditLogService.getAuditLogById(globalEntry.getId()));
    }

    @Test
    void auditFailureRollsBackBusinessMutation() {
        authenticate(superAdminId, null, "PLATFORM_SUPER_ADMIN");
        assertThrows(RuntimeException.class, () ->
                auditLogService.record(
                        AuditAction.CREATE_USER,
                        "USER",
                        999L,
                        999999999L, // nonexistent tenant FK triggers rollback
                        superAdminId,
                        null,
                        Map.of("userId", 999L, "status", "ACTIVE")
                )
        );
        assertEquals(0, auditLogRepository.findAll().stream()
                .filter(l -> Long.valueOf(999L).equals(l.getEntityId()))
                .count());
    }

    @Test
    void auditInsertFailureRollsBackRefillInSharedTransaction() {
        authenticate(inventoryStaffAId, tenantAId, "INVENTORY_STAFF");
        BigDecimal beforeVolume = jdbc.queryForObject(
                "SELECT current_volume_ml FROM machine_slots WHERE id = ?", BigDecimal.class, slotId);
        assertNotNull(beforeVolume);
        Long beforeRefills = jdbc.queryForObject(
                "SELECT COUNT(*) FROM refills WHERE slot_id = ?", Long.class, slotId);
        Long beforeTransactions = jdbc.queryForObject(
                "SELECT COUNT(*) FROM inventory_transactions WHERE slot_id = ?", Long.class, slotId);
        Long beforeAudit = jdbc.queryForObject(
                "SELECT COUNT(*) FROM audit_logs WHERE tenant_id = ?", Long.class, tenantAId);

        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        assertThrows(DataIntegrityViolationException.class, () -> tx.executeWithoutResult(status -> {
            CreateRefillRequest request = new CreateRefillRequest();
            request.setSlotId(slotId);
            request.setVolumeMl(new BigDecimal("10.00"));
            RefillResponse refill = refillService.createRefill(request);
            assertNotNull(refill.id());
            assertEquals(beforeRefills + 1L, jdbc.queryForObject(
                    "SELECT COUNT(*) FROM refills WHERE slot_id = ?", Long.class, slotId));
            assertEquals(beforeAudit + 1L, jdbc.queryForObject(
                    "SELECT COUNT(*) FROM audit_logs WHERE tenant_id = ?", Long.class, tenantAId));

            // Super admin is allowed to record across tenants. An absent parent forces
            // a real MySQL FK violation in saveAndFlush, within the refill transaction.
            authenticate(superAdminId, null, "PLATFORM_SUPER_ADMIN");
            long missingTenant = Long.MAX_VALUE;
            assertEquals(0L, jdbc.queryForObject(
                    "SELECT COUNT(*) FROM tenants WHERE id = ?", Long.class, missingTenant));
            auditLogService.record(AuditAction.CREATE_USER, "USER", inventoryStaffAId,
                    missingTenant, superAdminId, null,
                    Map.of("userId", inventoryStaffAId, "status", "ACTIVE"));
        }));

        BigDecimal afterVolume = jdbc.queryForObject(
                "SELECT current_volume_ml FROM machine_slots WHERE id = ?", BigDecimal.class, slotId);
        assertNotNull(afterVolume);
        assertEquals(0, beforeVolume.compareTo(afterVolume));
        assertEquals(beforeRefills, jdbc.queryForObject(
                "SELECT COUNT(*) FROM refills WHERE slot_id = ?", Long.class, slotId));
        assertEquals(beforeTransactions, jdbc.queryForObject(
                "SELECT COUNT(*) FROM inventory_transactions WHERE slot_id = ?", Long.class, slotId));
        assertEquals(beforeAudit, jdbc.queryForObject(
                "SELECT COUNT(*) FROM audit_logs WHERE tenant_id = ?", Long.class, tenantAId));
    }

    private void authenticate(Long userId, Long tenantId, String role) {
        CurrentUserPrincipal principal = new CurrentUserPrincipal(
                userId, "user_" + userId, tenantId, tenantId == null ? null : "T" + tenantId, Set.of(role));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        principal,
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + role))
                )
        );
    }

    private long insertUser(Long tenantId, String username, String roleCode) {
        long userId = insert("users",
                "tenant_id", tenantId,
                "username", username,
                "email", username + "@example.com",
                "password_hash", "$2a$10$dummyhashfortestingonly1234567890123456789012",
                "full_name", username,
                "status", "ACTIVE");
        Long roleId = jdbc.queryForObject("SELECT id FROM roles WHERE code = ?", Long.class, roleCode);
        jdbc.update("INSERT INTO user_roles (user_id, role_id) VALUES (?, ?)", userId, roleId);
        return userId;
    }

    private long insert(String table, Object... pairs) {
        Map<String, Object> cols = new java.util.LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            cols.put((String) pairs[i], pairs[i + 1]);
        }
        Number key = new SimpleJdbcInsert(jdbc)
                .withTableName(table)
                .usingGeneratedKeyColumns("id")
                .usingColumns(cols.keySet().toArray(new String[0]))
                .executeAndReturnKey(cols);
        return key.longValue();
    }
}
