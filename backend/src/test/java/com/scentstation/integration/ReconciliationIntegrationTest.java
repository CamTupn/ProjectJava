package com.scentstation.integration;

import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.contract.DispenseNotice;
import com.scentstation.dto.request.DispenseReconciliationRequest;
import com.scentstation.dto.request.OrderReconciliationRequest;
import com.scentstation.entity.*;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.service.DispenseReconciliationService;
import com.scentstation.service.DispenseService;
import com.scentstation.service.OrderReconciliationService;
import com.scentstation.service.ReconciliationQueryService;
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
class ReconciliationIntegrationTest extends com.scentstation.integration.ContainerDatabaseSupport {
    @Autowired JdbcTemplate jdbc;
    @Autowired DispenseReconciliationService reconciliation;
    @Autowired OrderReconciliationService orderReconciliation;
    @Autowired DispenseService dispense;
    @Autowired ReconciliationQueryService query;
    private long tenant, otherTenant, actor, otherActor, product, machine, slot, order, command, evidence;
    private String suffix, token;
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
    private void fixture(boolean customer, boolean success) {
        if (customer) {
            order = insert("orders", "tenant_id", tenant, "machine_id", machine, "slot_id", slot,
                    "product_id", product, "product_name_snapshot", "REC perfume", "unit_price", new BigDecimal("10000.00"),
                    "currency", "VND", "status", "REVIEW", "expires_at", java.sql.Timestamp.valueOf("2030-01-01 00:00:00"));
        }
        command = insert("dispense_commands", "command_token", token, "order_id", customer ? Long.valueOf(order) : null,
                "machine_id", machine, "slot_id", slot, "command_type", customer ? "CUSTOMER_ORDER" : "DIAGNOSTIC",
                "volume_ml", ONE, "status", "UNCERTAIN");
        evidence = insert("device_events", "machine_id", machine, "event_type", "RESULT", "severity", "INFO",
                "message", "Command result [" + token + "]: " + (success ? "SUCCESS" : "FAILED"),
                "payload", "{\"volumeDispensedMl\":" + (success ? "1.00" : "0.00") + "}");
    }
    private DispenseReconciliationRequest request(boolean success) {
        return new DispenseReconciliationRequest(success ? DispenseReconciliationRequest.Outcome.SUCCESS : DispenseReconciliationRequest.Outcome.FAILED,
                success ? ONE : BigDecimal.ZERO, success ? ReconciliationReason.DEVICE_RESULT_VERIFIED : ReconciliationReason.DISPENSE_FAILURE_VERIFIED,
                ReconciliationEvidenceType.DEVICE_EVENT, evidence);
    }
    @Test void successDeductsOnceAndClearsUnreconciledFlag() {
        fixture(false, true);
        var first = reconciliation.reconcile(command, request(true));
        assertTrue(first.inventoryChanged()); assertFalse(first.slotHasUnreconciledCommands());
        assertFalse(reconciliation.reconcile(command, request(true)).inventoryChanged());
        assertState("SUCCESS", "19.00", 1, 1, 1);
    }
    @Test void failureDoesNotDeduct() {
        fixture(false, false);
        assertFalse(reconciliation.reconcile(command, request(false)).slotHasUnreconciledCommands());
        assertState("FAILED", "20.00", 1, 0, 1);
    }
    @Test void concurrentAdministratorsDeductOnlyOnce() throws Exception {
        fixture(false, true);
        List<Boolean> results = race(() -> asActor(), () -> asActor());
        assertEquals(1, results.stream().filter(Boolean::booleanValue).count());
        assertState("SUCCESS", "19.00", 1, 1, 1);
    }
    @Test void deviceResultCompetesWithManualReconciliation() throws Exception {
        fixture(true, true);
        paid();
        race(() -> asActor(), () -> {
            dispense.recordNotice(new DispenseNotice(token, machine, DispenseExecutionStatus.SUCCESS, null, null, ONE));
            return true;
        });
        assertEquals("SUCCESS", status()); assertVolume("19.00");
        assertEquals(1, executions()); assertEquals(1, transactions());
        assertEquals("DISPENSED", orderStatus());
    }
    @Test void insufficientStockRollsBackCommandAndExecution() {
        fixture(false, true);
        jdbc.update("UPDATE machine_slots SET current_volume_ml=0.50 WHERE id=?", slot);
        assertThrows(ResourceConflictException.class, () -> reconciliation.reconcile(command, request(true)));
        assertState("UNCERTAIN", "0.50", 0, 0, 0);
    }
    @Test void auditForeignKeyFailureRollsBackAllChanges() {
        fixture(false, true);
        assertEquals(0, count("SELECT COUNT(*) FROM users WHERE id=?", Long.MAX_VALUE));
        authenticate(Long.MAX_VALUE, tenant);
        assertThrows(DataIntegrityViolationException.class, () -> reconciliation.reconcile(command, request(true)));
        assertState("UNCERTAIN", "20.00", 0, 0, 0);
    }
    @Test void otherTenantCannotReadOrMutateCommand() {
        fixture(false, true);
        authenticate(otherActor, otherTenant);
        assertThrows(ResourceNotFoundException.class, () -> query.command(command));
        assertThrows(ResourceNotFoundException.class, () -> reconciliation.reconcile(command, request(true)));
        assertState("UNCERTAIN", "20.00", 0, 0, 0);
    }
    @Test void orderClosesOnlyAfterVerifiedExecutionAndValidPayment() {
        fixture(true, true); paid();
        var physical = reconciliation.reconcile(command, request(true));
        assertEquals("REVIEW", orderStatus());
        var input = new OrderReconciliationRequest(ReconciliationReason.DEVICE_RESULT_VERIFIED,
                ReconciliationEvidenceType.DISPENSE_EXECUTION, physical.executionId());
        assertEquals("RESOLVED", orderReconciliation.reconcile(order, input).disposition());
        assertEquals("DISPENSED", orderStatus());
        assertFalse(orderReconciliation.reconcile(order, input).inventoryChanged());
        assertState("SUCCESS", "19.00", 1, 1, 1);
        assertEquals(1, count("SELECT COUNT(*) FROM audit_logs WHERE action='RECONCILE_ORDER' AND entity_id=?", order));
    }
    @Test void failedPaidOrderRemainsForPaymentReview() {
        fixture(true, false); paid();
        var physical = reconciliation.reconcile(command, request(false));
        var result = orderReconciliation.reconcile(order, new OrderReconciliationRequest(
                ReconciliationReason.DISPENSE_FAILURE_VERIFIED, ReconciliationEvidenceType.DISPENSE_EXECUTION, physical.executionId()));
        assertEquals("PAYMENT_REVIEW_REQUIRED", result.disposition()); assertEquals("REVIEW", orderStatus());
        assertEquals("SUCCESS", jdbc.queryForObject("SELECT status FROM payments WHERE order_id=?", String.class, order));
        assertState("FAILED", "20.00", 1, 0, 1);
    }
    private void paid() {
        insert("payments", "order_id", order, "payment_ref", "RP" + suffix, "provider", "MOCK",
                "amount", new BigDecimal("10000.00"), "currency", "VND", "status", "SUCCESS",
                "paid_at", java.sql.Timestamp.valueOf("2026-01-01 00:00:00"));
    }
    private boolean asActor() {
        authenticate(actor, tenant);
        try { return reconciliation.reconcile(command, request(true)).inventoryChanged(); }
        finally { SecurityContextHolder.clearContext(); }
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
    private String orderStatus() { return jdbc.queryForObject("SELECT status FROM orders WHERE id=?", String.class, order); }
    private void assertVolume(String volume) { assertEquals(0, new BigDecimal(volume).compareTo(jdbc.queryForObject("SELECT current_volume_ml FROM machine_slots WHERE id=?", BigDecimal.class, slot))); }
    private int executions() { return count("SELECT COUNT(*) FROM dispense_executions WHERE command_id=?", command); }
    private int transactions() { return count("SELECT COUNT(*) FROM inventory_transactions WHERE slot_id=?", slot); }
    private int count(String sql, long id) { return jdbc.queryForObject(sql, Integer.class, id); }
    private void authenticate(long id, long scope) {
        var principal = new CurrentUserPrincipal(id, "rec_" + id, scope, "REC", Set.of("BRAND_ADMIN"));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(principal, null, List.of(new SimpleGrantedAuthority("ROLE_BRAND_ADMIN"))));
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
        if (tenant != 0) { jdbc.update("DELETE FROM audit_logs WHERE tenant_id=?", tenant); jdbc.update("DELETE FROM alerts WHERE tenant_id=?", tenant); }
        if (slot != 0) jdbc.update("DELETE FROM inventory_transactions WHERE slot_id=?", slot);
        if (command != 0) { jdbc.update("DELETE FROM dispense_executions WHERE command_id=?", command); jdbc.update("DELETE FROM dispense_commands WHERE id=?", command); }
        if (order != 0) { jdbc.update("DELETE FROM payments WHERE order_id=?", order); jdbc.update("DELETE FROM orders WHERE id=?", order); }
        if (machine != 0) jdbc.update("DELETE FROM device_events WHERE machine_id=?", machine);
        if (slot != 0) jdbc.update("DELETE FROM machine_slots WHERE id=?", slot);
        if (machine != 0) jdbc.update("DELETE FROM machines WHERE id=?", machine);
        if (product != 0) jdbc.update("DELETE FROM products WHERE id=?", product);
        for (long id : new long[]{actor,otherActor}) if (id != 0) { jdbc.update("DELETE FROM user_roles WHERE user_id=?", id); jdbc.update("DELETE FROM users WHERE id=?", id); }
        if (otherTenant != 0) jdbc.update("DELETE FROM tenants WHERE id=?", otherTenant);
        if (tenant != 0) jdbc.update("DELETE FROM tenants WHERE id=?", tenant);
    }
}
