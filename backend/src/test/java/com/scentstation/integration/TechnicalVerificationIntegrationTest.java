package com.scentstation.integration;

import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.contract.DispenseNotice;
import com.scentstation.entity.*;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.service.TechnicalVerificationService;
import com.scentstation.service.TechnicalVerificationApprovalService;
import com.scentstation.service.TechnicalVerificationQueryService;
import com.scentstation.dto.request.TechnicalVerificationRequest;
import com.scentstation.dto.request.TechnicalVerificationDecisionRequest;
import org.springframework.security.access.AccessDeniedException;
import com.scentstation.service.DispenseService;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import static org.junit.jupiter.api.Assertions.*;

/** Real MySQL transactions; no external broker or production data. */
@SpringBootTest(properties = {"dispense.scheduler.enabled=false", "monitoring.scheduler.enabled=false",
        "scentstation.mqtt.enabled=false"})
@ActiveProfiles("integration")
@EnabledIfEnvironmentVariable(named = "RUN_INTEGRATION_TESTS", matches = "true")
class TechnicalVerificationIntegrationTest extends com.scentstation.integration.ContainerDatabaseSupport {
    @Autowired JdbcTemplate jdbc;
    @Autowired TechnicalVerificationService verification;
    @Autowired TechnicalVerificationApprovalService approval;
    @Autowired TechnicalVerificationQueryService reports;
    @Autowired DispenseService dispense;
    private long tenant, otherTenant, actor, otherActor, product, machine, slot, command;
    private String suffix, token;
    private long technician, secondAdmin, ticket, log, report;
    private boolean safeDatabase;
    private static final BigDecimal ONE = new BigDecimal("1.00");
    private static final BigDecimal INITIAL = new BigDecimal("20.00");

    @BeforeEach void setup() {
        assertEquals("scentstation_test", jdbc.queryForObject("SELECT DATABASE()", String.class));
        safeDatabase = true;
        suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        token = "rec-" + suffix;
        tenant = insert("tenants", "name", "REC A " + suffix, "code", "RA" + suffix, "status", "ACTIVE");
        otherTenant = insert("tenants", "name", "REC B " + suffix, "code", "RB" + suffix, "status", "ACTIVE");
        actor = user(tenant, "a"); otherActor = user(otherTenant, "b");
        technician = user(tenant, "tech"); secondAdmin = user(tenant, "admin2");
        jdbc.update("DELETE FROM user_roles WHERE user_id=?", technician);
        jdbc.update("INSERT INTO user_roles(user_id,role_id) SELECT ?,id FROM roles WHERE code='TECHNICIAN'", technician);
        product = insert("products", "tenant_id", tenant, "sku", "R" + suffix, "name", "REC perfume",
                "price", new BigDecimal("10000.00"), "volume_per_spray_ml", ONE, "status", "ACTIVE");
        machine = insert("machines", "tenant_id", tenant, "machine_code", "RM" + suffix,
                "serial_number", "RS" + suffix, "device_identity", "RD" + suffix,
                "connection_status", "ONLINE", "operational_status", "ACTIVE");
        slot = insert("machine_slots", "machine_id", machine, "slot_number", 1, "product_id", product,
                "capacity_ml", new BigDecimal("50.00"), "current_volume_ml", INITIAL,
                "low_stock_threshold_ml", new BigDecimal("5.00"), "status", "AVAILABLE");
        authenticate(actor, tenant);
    }
    private void fixture() {
        command = insert("dispense_commands", "command_token", token, "machine_id", machine,
                "slot_id", slot, "command_type", "DIAGNOSTIC", "volume_ml", ONE, "status", "UNCERTAIN",
                "created_at", java.sql.Timestamp.valueOf(java.time.LocalDateTime.now(java.time.ZoneOffset.UTC).minusMinutes(5)));
        ticket = insert("maintenance_tickets", "tenant_id", tenant, "machine_id", machine,
                "assigned_to_user_id", technician, "reported_by_user_id", actor, "title", "Verification " + suffix,
                "priority", "MEDIUM", "status", "IN_PROGRESS");
        log = insert("maintenance_logs", "ticket_id", ticket, "performed_by_user_id", technician,
                "action", "WORK_LOG", "description", "{\"description\":\"[DISPENSE #" + command + "] Test fixture: local execution record checked\"}",
                "created_at", java.sql.Timestamp.valueOf(java.time.LocalDateTime.now(java.time.ZoneOffset.UTC).minusMinutes(1)));
    }
    private TechnicalVerificationRequest request(TechnicalVerificationRequest.Outcome outcome, BigDecimal volume) {
        return new TechnicalVerificationRequest(log, outcome, volume);
    }
    private long submit(TechnicalVerificationRequest.Outcome outcome, BigDecimal volume) {
        authenticate(technician, tenant, "TECHNICIAN");
        try { return verification.submit(command, request(outcome, volume)).getId(); }
        finally { SecurityContextHolder.clearContext(); }
    }
    private void prepare(TechnicalVerificationRequest.Outcome outcome, BigDecimal volume) {
        fixture(); report = submit(outcome, volume); authenticate(actor, tenant);
    }
    private TechnicalVerificationApprovalService.Result approve() {
        return approval.decide(command, report, new TechnicalVerificationDecisionRequest(
                TechnicalVerificationDecisionRequest.Decision.APPROVE, null));
    }
    private int reportsCount() { return count("SELECT COUNT(*) FROM audit_logs WHERE action='SUBMIT_TECHNICAL_VERIFICATION' AND entity_id=?", command); }
    private int decisionsCount() { return count("SELECT COUNT(*) FROM audit_logs WHERE entity_type='TECHNICAL_VERIFICATION' AND entity_id=? AND action IN ('APPROVE_TECHNICAL_VERIFICATION','REJECT_TECHNICAL_VERIFICATION')", report); }
    private void unchanged() { assertState("UNCERTAIN", "20.00", 0, 0, 0); assertEquals(0, decisionsCount()); }
    private void settled() { assertState("SUCCESS", "19.00", 1, 1, 1); assertEquals(1, decisionsCount()); }
    @Test void submitStoresPendingWithoutPhysicalChanges() {
        prepare(TechnicalVerificationRequest.Outcome.SUCCESS, ONE);
        assertEquals(1, reportsCount()); unchanged();
        var view = reports.list(command, 0, 20).getContent().getFirst();
        assertEquals(report, view.reportId()); assertEquals("PENDING", view.status());
        assertEquals(log, view.maintenanceLogId());
    }
    @Test void duplicateLogRejected() {
        prepare(TechnicalVerificationRequest.Outcome.SUCCESS, ONE);
        assertThrows(ResourceConflictException.class, () -> submit(TechnicalVerificationRequest.Outcome.SUCCESS, ONE));
        assertEquals(1, reportsCount()); unchanged();
    }
    @Test void concurrentSubmissionsOnlyOneReport() throws Exception {
        fixture();
        Callable<Boolean> task = () -> {
            try { submit(TechnicalVerificationRequest.Outcome.SUCCESS, ONE); return true; }
            catch (ResourceConflictException ex) { assertTrue(ex.getMessage().contains("already exists")); return false; }
        };
        assertEquals(1, race(task, task).stream().filter(Boolean::booleanValue).count());
        assertEquals(1, reportsCount()); unchanged();
    }
    @Test void approvalSuccessDeductsOnce() {
        prepare(TechnicalVerificationRequest.Outcome.SUCCESS, ONE);
        assertTrue(approve().inventoryChanged()); settled();
        assertEquals("APPROVED", reports.list(command, 0, 20).getContent().getFirst().status());
        assertThrows(ResourceConflictException.class, this::approve); settled();
    }
    @Test void approvalFailureNeverDeducts() {
        prepare(TechnicalVerificationRequest.Outcome.FAILED, BigDecimal.ZERO);
        assertFalse(approve().inventoryChanged());
        assertState("FAILED", "20.00", 1, 0, 1); assertEquals(1, decisionsCount());
    }
    @Test void rejectionKeepsCommandUncertain() {
        prepare(TechnicalVerificationRequest.Outcome.SUCCESS, ONE);
        assertEquals("REJECTED", approval.decide(command, report, new TechnicalVerificationDecisionRequest(
                TechnicalVerificationDecisionRequest.Decision.REJECT,
                TechnicalVerificationDecisionRequest.RejectionReason.INSUFFICIENT_EVIDENCE)).decision());
        assertState("UNCERTAIN", "20.00", 0, 0, 0); assertEquals(1, decisionsCount());
        assertThrows(ResourceConflictException.class, this::approve);
    }
    private boolean concurrentApprove(long reviewer) {
        authenticate(reviewer, tenant);
        try { approve(); return true; }
        catch (ResourceConflictException ex) { assertTrue(ex.getMessage().contains("already decided")); return false; }
        finally { SecurityContextHolder.clearContext(); }
    }
    @Test void concurrentApprovalsOnlyOneDecision() throws Exception {
        prepare(TechnicalVerificationRequest.Outcome.SUCCESS, ONE);
        assertEquals(1, race(() -> concurrentApprove(actor), () -> concurrentApprove(secondAdmin)).stream().filter(Boolean::booleanValue).count());
        settled();
    }
    @Test void deviceResultCompetesWithApproval() throws Exception {
        prepare(TechnicalVerificationRequest.Outcome.SUCCESS, ONE);
        race(() -> {
            authenticate(actor, tenant);
            try { approve(); return true; }
            catch (ResourceConflictException ex) { assertTrue(ex.getMessage().contains("no longer uncertain")); return false; }
            finally { SecurityContextHolder.clearContext(); }
        }, () -> { dispense.recordNotice(new DispenseNotice(token, machine, DispenseExecutionStatus.SUCCESS, null, null, ONE)); return true; });
        assertEquals("SUCCESS", status()); assertVolume("19.00"); assertEquals(1, executions()); assertEquals(1, transactions());
        assertTrue(decisionsCount() <= 1);
    }
    @Test void deviceResultFirstDeductsStockAndPreventsStaleApproval() {
        prepare(TechnicalVerificationRequest.Outcome.SUCCESS, ONE);
        var notice = new DispenseNotice(token, machine, DispenseExecutionStatus.SUCCESS, null, null, ONE);
        dispense.recordNotice(notice);
        assertState("SUCCESS", "19.00", 1, 1, 0);
        assertThrows(ResourceConflictException.class, this::approve);
        dispense.recordNotice(notice);
        assertState("SUCCESS", "19.00", 1, 1, 0);
        assertEquals(0, decisionsCount());
    }
    @Test void conflictingLateResultCannotOverwriteApproval() {
        prepare(TechnicalVerificationRequest.Outcome.SUCCESS, ONE); approve();
        assertThrows(ResourceConflictException.class, () -> dispense.recordNotice(new DispenseNotice(token, machine, DispenseExecutionStatus.FAILED, null, null, BigDecimal.ZERO)));
        settled();
    }
    @Test void otherTenantCannotApprove() {
        prepare(TechnicalVerificationRequest.Outcome.SUCCESS, ONE); authenticate(otherActor, otherTenant);
        assertThrows(ResourceNotFoundException.class, this::approve); unchanged();
    }
    @Test void submitterCannotApproveEvenWithManagerRole() {
        prepare(TechnicalVerificationRequest.Outcome.SUCCESS, ONE); authenticate(technician, tenant);
        assertThrows(AccessDeniedException.class, this::approve); unchanged();
    }
    @Test void auditForeignKeyFailureRollsBackApproval() {
        prepare(TechnicalVerificationRequest.Outcome.SUCCESS, ONE); authenticate(Long.MAX_VALUE, tenant);
        assertThrows(DataIntegrityViolationException.class, this::approve); unchanged();
    }
    @Test void partialReportCannotBeApproved() {
        prepare(TechnicalVerificationRequest.Outcome.PARTIAL, new BigDecimal("0.50"));
        assertThrows(ResourceConflictException.class, this::approve); unchanged();
    }
    @Test void reassignedTicketInvalidatesApproval() {
        prepare(TechnicalVerificationRequest.Outcome.SUCCESS, ONE);
        jdbc.update("UPDATE maintenance_tickets SET assigned_to_user_id=? WHERE id=?", secondAdmin, ticket);
        assertThrows(ResourceNotFoundException.class, this::approve); unchanged();
    }
    private List<Boolean> race(Callable<Boolean> a, Callable<Boolean> b) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2), start = new CountDownLatch(1);
        try {
            Future<Boolean> f = pool.submit(() -> { ready.countDown(); if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("start timeout"); return a.call(); });
            Future<Boolean> g = pool.submit(() -> { ready.countDown(); if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("start timeout"); return b.call(); });
            assertTrue(ready.await(10, TimeUnit.SECONDS)); start.countDown();
            return List.of(f.get(30, TimeUnit.SECONDS), g.get(30, TimeUnit.SECONDS));
        } finally { start.countDown(); pool.shutdownNow(); assertTrue(pool.awaitTermination(60, TimeUnit.SECONDS)); }
    }
    private void assertState(String expected, String volume, int exec, int tx, int audit) {
        assertEquals(expected, status()); assertVolume(volume); assertEquals(exec, executions()); assertEquals(tx, transactions());
        assertEquals(audit, count("SELECT COUNT(*) FROM audit_logs WHERE action='RECONCILE_DISPENSE' AND entity_id=?", command));
    }
    private String status() { return jdbc.queryForObject("SELECT status FROM dispense_commands WHERE id=?", String.class, command); }
    private void assertVolume(String volume) {
        BigDecimal actual = jdbc.queryForObject("SELECT current_volume_ml FROM machine_slots WHERE id=?", BigDecimal.class, slot);
        assertEquals(0, new BigDecimal(volume).compareTo(actual), "Expected stock " + volume + " ml, actual " + actual + " ml");
    }
    private int executions() { return count("SELECT COUNT(*) FROM dispense_executions WHERE command_id=?", command); }
    private int transactions() { return count("SELECT COUNT(*) FROM inventory_transactions WHERE slot_id=?", slot); }
    private int count(String sql, long id) { return jdbc.queryForObject(sql, Integer.class, id); }
    private void authenticate(long id, long scope) { authenticate(id, scope, "BRAND_ADMIN"); }
    private void authenticate(long id, long scope, String role) {
        var principal = new CurrentUserPrincipal(id, "rec_" + id, scope, "REC", Set.of(role));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + role))));
    }
    private long user(long scope, String tag) {
        String username = "rec_" + tag + suffix;
        long id = insert("users", "tenant_id", scope, "username", username, "email", username + "@example.com",
                "password_hash", "$2a$10$dummyhashfortestingonly1234567890123456789012", "full_name", username, "status", "ACTIVE");
        jdbc.update("INSERT INTO user_roles(user_id,role_id) SELECT ?,id FROM roles WHERE code='BRAND_ADMIN'", id);
        return id;
    }
    private long insert(String table, Object... pairs) {
        Map<String,Object> values = new LinkedHashMap<>();
        for (int i=0;i<pairs.length;i+=2) values.put((String)pairs[i], pairs[i+1]);
        return new SimpleJdbcInsert(jdbc).withTableName(table).usingGeneratedKeyColumns("id")
                .usingColumns(values.keySet().toArray(new String[0])).executeAndReturnKey(values).longValue();
    }
    @AfterEach void cleanup() {
        SecurityContextHolder.clearContext();
        if (!safeDatabase) return;
        if (log != 0) jdbc.update("DELETE FROM maintenance_logs WHERE id=?", log);
        if (ticket != 0) jdbc.update("DELETE FROM maintenance_tickets WHERE id=?", ticket);
        if (tenant != 0) { jdbc.update("DELETE FROM audit_logs WHERE tenant_id=?", tenant); jdbc.update("DELETE FROM alerts WHERE tenant_id=?", tenant); }
        if (slot != 0) jdbc.update("DELETE FROM inventory_transactions WHERE slot_id=?", slot);
        if (command != 0) { jdbc.update("DELETE FROM dispense_executions WHERE command_id=?", command); jdbc.update("DELETE FROM dispense_commands WHERE id=?", command); }
        if (machine != 0) jdbc.update("DELETE FROM device_events WHERE machine_id=?", machine);
        if (slot != 0) jdbc.update("DELETE FROM machine_slots WHERE id=?", slot);
        if (machine != 0) jdbc.update("DELETE FROM machines WHERE id=?", machine);
        if (product != 0) jdbc.update("DELETE FROM products WHERE id=?", product);
        for (long id : new long[]{actor,otherActor,technician,secondAdmin}) if (id != 0) { jdbc.update("DELETE FROM user_roles WHERE user_id=?", id); jdbc.update("DELETE FROM users WHERE id=?", id); }
        if (otherTenant != 0) jdbc.update("DELETE FROM tenants WHERE id=?", otherTenant);
        if (tenant != 0) jdbc.update("DELETE FROM tenants WHERE id=?", tenant);
    }
}
