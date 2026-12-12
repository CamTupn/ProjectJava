package com.scentstation.integration;

import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.contract.*;
import com.scentstation.dto.request.CreateRefillRequest;
import com.scentstation.entity.*;
import com.scentstation.scheduler.InventoryAlertEventHandler;
import com.scentstation.service.*;
import com.scentstation.scheduler.HeartbeatMonitor;
import com.scentstation.repository.MonitoringLockRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "dispense.scheduler.enabled=false",
        "scentstation.mqtt.enabled=false",
        "monitoring.scheduler.enabled=false",
        "monitoring.inventory-mismatch-tolerance-ml=15",
        "spring.jpa.open-in-view=false"
})
@ActiveProfiles("integration")
@EnabledIfEnvironmentVariable(named = "RUN_INTEGRATION_TESTS", matches = "true")
@Import(MonitoringIntegrationTest.ListenerConfig.class)
class MonitoringIntegrationTest extends com.scentstation.integration.ContainerDatabaseSupport {

    // Enable the real AFTER_COMMIT listener only in this test context,
    // without enabling either background monitoring job.
    @TestConfiguration(proxyBeanMethods = false)
    static class ListenerConfig {
        @Bean
        InventoryAlertEventHandler integrationInventoryAlertListener(StockAlertService service) {
            return new InventoryAlertEventHandler(service);
        }
    }

    @Autowired private JdbcTemplate jdbc;
    @Autowired private MonitoringService monitoring;
    @Autowired private AlertService alerts;
    @Autowired private StockAlertService stockAlerts;
    @Autowired private RefillService refills;
    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private MonitoringLockRepository monitoringLockRepository;

    private long tenantId, otherTenantId, productId, machineId, slotId, actorId;
    private String identity;

    @BeforeEach
    void setup() {
        assertEquals("scentstation_test", jdbc.queryForObject("SELECT DATABASE()", String.class));
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        identity = "MON-D-" + suffix;
        tenantId = insert("tenants", "name", "Monitoring IT " + suffix,
                "code", "MON" + suffix, "status", "ACTIVE");
        otherTenantId = insert("tenants", "name", "Other Monitoring IT " + suffix,
                "code", "OTHER" + suffix, "status", "ACTIVE");
        actorId = insert("users", "tenant_id", tenantId, "username", "mon" + suffix,
                "email", "mon" + suffix + "@example.test", "password_hash", "not-a-login-hash",
                "full_name", "Monitoring test", "status", "ACTIVE",
                "created_at", LocalDateTime.now(ZoneOffset.UTC), "updated_at", LocalDateTime.now(ZoneOffset.UTC));
        productId = insert("products", "tenant_id", tenantId, "sku", "MON" + suffix,
                "name", "Monitoring fragrance", "price", new BigDecimal("5000.00"),
                "volume_per_spray_ml", new BigDecimal("0.12"), "status", "ACTIVE");
        machineId = insert("machines", "tenant_id", tenantId,
                "machine_code", "MON-M-" + suffix, "serial_number", "MON-S-" + suffix,
                "device_identity", identity, "connection_status", "OFFLINE",
                "operational_status", "ACTIVE");
        slotId = insert("machine_slots", "machine_id", machineId, "slot_number", 1,
                "product_id", productId, "capacity_ml", new BigDecimal("100.00"),
                "current_volume_ml", new BigDecimal("30.00"),
                "low_stock_threshold_ml", new BigDecimal("10.00"), "status", "AVAILABLE");
    }

    @AfterEach
    void cleanup() {
        SecurityContextHolder.clearContext();
        if (tenantId != 0) jdbc.update("DELETE FROM audit_logs WHERE tenant_id=?", tenantId);
        if (tenantId != 0) jdbc.update("DELETE FROM alerts WHERE tenant_id=?", tenantId);
        if (slotId != 0) {
            jdbc.update("DELETE FROM inventory_transactions WHERE slot_id=?", slotId);
            jdbc.update("DELETE FROM refills WHERE slot_id=?", slotId);
        }
        if (machineId != 0) {
            jdbc.update("DELETE FROM sensor_readings WHERE machine_id=?", machineId);
            jdbc.update("DELETE FROM device_events WHERE machine_id=?", machineId);
        }
        if (slotId != 0) jdbc.update("DELETE FROM machine_slots WHERE id=?", slotId);
        if (machineId != 0) jdbc.update("DELETE FROM machines WHERE id=?", machineId);
        if (productId != 0) jdbc.update("DELETE FROM products WHERE id=?", productId);
        if (actorId != 0) jdbc.update("DELETE FROM users WHERE id=?", actorId);
        if (otherTenantId != 0) jdbc.update("DELETE FROM tenants WHERE id=?", otherTenantId);
        if (tenantId != 0) jdbc.update("DELETE FROM tenants WHERE id=?", tenantId);
    }

    @Test
    void heartbeatReconnectResolvesOfflineAlertAndPreservesOperationalStatus() {
        insert("alerts", "tenant_id", tenantId, "machine_id", machineId,
                "alert_type", "MACHINE_OFFLINE", "title", "Offline", "status", "OPEN");
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        monitoring.processHeartbeat(new Heartbeat(machineId, identity, now));
        var state = monitoring.getMachineMonitoring(machineId, tenantId);
        assertEquals("ONLINE", state.getConnectionStatus());
        assertEquals("ACTIVE", state.getOperationalStatus());
        assertEquals(LocalDateTime.ofInstant(now, ZoneOffset.UTC), state.getLastPingAt());
        assertEquals(1, alertCount("MACHINE_OFFLINE", "RESOLVED"));
        assertEquals(0, state.getActiveAlertCount());
    }

    @Test
    void invalidIdentityDoesNotChangeMachine() {
        monitoring.processHeartbeat(new Heartbeat(machineId, "WRONG", Instant.now()));
        var state = monitoring.getMachineMonitoring(machineId, tenantId);
        assertEquals("OFFLINE", state.getConnectionStatus());
        assertNull(state.getLastPingAt());
    }

    @Test
    void staleHeartbeatDoesNotOverwriteLatestTimestamp() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        monitoring.processHeartbeat(new Heartbeat(machineId, identity, now));
        monitoring.processHeartbeat(new Heartbeat(machineId, identity, now.minusSeconds(60)));
        assertEquals(LocalDateTime.ofInstant(now, ZoneOffset.UTC),
                monitoring.getMachineMonitoring(machineId, tenantId).getLastPingAt());
    }

    @Test
    void telemetryPersistsWithoutChangingInventory() {
        monitoring.processTelemetry(new Telemetry(machineId, identity, slotId,
                "VOLUME_ML", new BigDecimal("29.00"), "ml", Instant.now()));
        var page = monitoring.getSensorReadings(machineId, tenantId, Pageable.unpaged());
        assertEquals(1, page.getTotalElements());
        assertEquals(0, new BigDecimal("29.00").compareTo(page.getContent().get(0).getSensorValue()));
        assertVolume("30.00");
        assertEquals(0, alertCount("INVENTORY_MISMATCH", "OPEN"));
    }

    @Test
    void invalidTelemetryIdentityDoesNotPersistReading() {
        monitoring.processTelemetry(new Telemetry(machineId, "WRONG", slotId,
                "VOLUME_ML", BigDecimal.ZERO, "ml", Instant.now()));
        assertEquals(0, monitoring.getSensorReadings(machineId, tenantId, Pageable.unpaged()).getTotalElements());
        assertVolume("30.00");
        assertEquals(0, alertCount("INVENTORY_MISMATCH", "OPEN"));
    }

    @Test
    void repeatedInventoryMismatchCreatesOnlyOneActiveAlert() {
        var reading = new Telemetry(machineId, identity, slotId,
                "VOLUME_ML", new BigDecimal("5.00"), "ml", Instant.now());
        monitoring.processTelemetry(reading);
        monitoring.processTelemetry(reading);
        assertEquals(2, monitoring.getSensorReadings(machineId, tenantId, Pageable.unpaged()).getTotalElements());
        assertEquals(1, alertCount("INVENTORY_MISMATCH", "OPEN"));
        assertVolume("30.00");
    }

    @Test
    void liquidLevelTelemetryCreatesInventoryMismatchAlert() {

        var reading = new Telemetry(
                machineId,
                identity,
                slotId,
                "LIQUID_LEVEL",
                new BigDecimal("5.00"),
                "ml",
                Instant.now());

        monitoring.processTelemetry(reading);

        assertEquals(
                1,
                monitoring.getSensorReadings(
                        machineId,
                        tenantId,
                        Pageable.unpaged()).getTotalElements());

        assertEquals(
                1,
                alertCount("INVENTORY_MISMATCH", "OPEN"));

        assertVolume("30.00");
    }

    @Test
    void faultPersistsEventsAndDeduplicatesActiveAlert() {

        var fault = new DeviceFault(
                machineId,
                identity,
                "TEST_FAULT",
                "Integration fault",
                "ERROR",
                Instant.now());

        monitoring.processDeviceFault(fault);

        Long firstEventId = jdbc.queryForObject(
                """
                        SELECT id
                        FROM device_events
                        WHERE machine_id = ?
                          AND event_type = 'FAULT'
                        """,
                Long.class,
                machineId);

        assertNotNull(firstEventId);

        monitoring.processDeviceFault(fault);

        var page = monitoring.getDeviceEvents(
                machineId,
                tenantId,
                Pageable.unpaged());

        assertEquals(2, page.getTotalElements());

        assertEquals(
                "FAULT",
                page.getContent().get(0).getEventType());

        assertEquals(
                "TEST_FAULT",
                page.getContent().get(0).getEventCode());

        assertEquals(
                1,
                alertCount("DEVICE_ERROR", "OPEN"));

        Long linkedEventId = jdbc.queryForObject(
                """
                        SELECT device_event_id
                        FROM alerts
                        WHERE tenant_id = ?
                          AND machine_id = ?
                          AND alert_type = 'DEVICE_ERROR'
                          AND status = 'OPEN'
                        """,
                Long.class,
                tenantId,
                machineId);

        assertEquals(firstEventId, linkedEventId);

        String severity = jdbc.queryForObject(
                """
                        SELECT severity
                        FROM alerts
                        WHERE tenant_id = ?
                          AND machine_id = ?
                          AND alert_type = 'DEVICE_ERROR'
                          AND status = 'OPEN'
                        """,
                String.class,
                tenantId,
                machineId);

        assertEquals("ERROR", severity);
    }

    @Test
    void stockTransitionsFromLowToEmptyToRecovered() {
        setStock("10.00", "LOW_STOCK");
        stockAlerts.reconcileSlot(machineId, slotId);
        stockAlerts.reconcileSlot(machineId, slotId);
        assertEquals(1, alertCount("LOW_STOCK", "OPEN"));
        setStock("0.00", "EMPTY");
        stockAlerts.reconcileSlot(machineId, slotId);
        assertEquals(1, alertCount("LOW_STOCK", "RESOLVED"));
        assertEquals(1, alertCount("EMPTY_SLOT", "OPEN"));
        setStock("30.00", "AVAILABLE");
        stockAlerts.reconcileSlot(machineId, slotId);
        assertEquals(1, alertCount("EMPTY_SLOT", "RESOLVED"));
        assertEquals(0, monitoring.getOverview(tenantId).getActiveAlerts());
    }

    @Test
    void actualRefillCommitsAndResolvesLowStockThroughListener() {
        prepareLowStock();
        authenticateInventoryStaff();
        var refill = refills.createRefill(refillRequest());
        assertNotNull(refill.id());
        assertVolume("25.00");
        assertEquals(1, alertCount("LOW_STOCK", "RESOLVED"));
        assertEquals(0, alertCount("LOW_STOCK", "OPEN"));
        assertEquals(1, count("SELECT COUNT(*) FROM inventory_transactions WHERE slot_id=? AND transaction_type='REFILL'", slotId));
    }

    @Test
    void rolledBackRefillDoesNotResolveAlertOrChangeStock() {
        prepareLowStock();
        authenticateInventoryStaff();
        new TransactionTemplate(transactionManager).executeWithoutResult(tx -> {
            refills.createRefill(refillRequest());
            assertVolume("25.00");
            assertEquals(1, alertCount("LOW_STOCK", "OPEN"));
            tx.setRollbackOnly();
        });
        assertVolume("5.00");
        assertEquals(1, alertCount("LOW_STOCK", "OPEN"));
        assertEquals(0, alertCount("LOW_STOCK", "RESOLVED"));
        assertEquals(0, count("SELECT COUNT(*) FROM inventory_transactions WHERE slot_id=?", slotId));
        assertEquals(0, count("SELECT COUNT(*) FROM refills WHERE slot_id=?", slotId));
    }

    @Test
    void actualTenantIsolationProtectsMachineAndAlert() {
        prepareLowStock();
        monitoring.processTelemetry(new Telemetry(machineId, identity, slotId,
                "VOLUME_ML", new BigDecimal("5.00"), "ml", Instant.now()));
        monitoring.processDeviceFault(new DeviceFault(machineId, identity, "TEST", "Fault", "ERROR", Instant.now()));
        Long alertId = jdbc.queryForObject("SELECT id FROM alerts WHERE tenant_id=? AND alert_type='LOW_STOCK'", Long.class, tenantId);
        assertNotFound(() -> monitoring.getMachineMonitoring(machineId, otherTenantId));
        assertNotFound(() -> monitoring.getSensorReadings(machineId, otherTenantId, Pageable.unpaged()));
        assertNotFound(() -> monitoring.getDeviceEvents(machineId, otherTenantId, Pageable.unpaged()));
        assertNotFound(() -> alerts.acknowledge(alertId, otherTenantId, null));
        assertNotFound(() -> alerts.resolve(alertId, otherTenantId, null, java.util.Set.of("OPERATIONS_MANAGER")));
        assertNotFound(() -> alerts.dismiss(alertId, otherTenantId, null, java.util.Set.of("OPERATIONS_MANAGER")));
        assertEquals(0, alerts.getAlerts(otherTenantId, null, null, Pageable.unpaged()).getTotalElements());
        assertEquals(0, monitoring.getOverview(otherTenantId).getTotalMachines());
        assertEquals(0, monitoring.getOverview(otherTenantId).getActiveAlerts());
        assertEquals(1, alertCount("LOW_STOCK", "OPEN"));
    }

    @Test
    void alertLifecyclePersistsAndRejectsInvalidTransition() {
        authenticateInventoryStaff();
        prepareLowStock();
        Long alertId = jdbc.queryForObject("SELECT id FROM alerts WHERE tenant_id=? AND alert_type='LOW_STOCK'", Long.class, tenantId);
        assertEquals(AlertStatus.ACKNOWLEDGED, alerts.acknowledge(alertId, tenantId, actorId).getStatus());
        assertEquals(1, alertCount("LOW_STOCK", "ACKNOWLEDGED"));
        assertEquals(AlertStatus.RESOLVED, alerts.resolve(alertId, tenantId, actorId, java.util.Set.of("INVENTORY_STAFF")).getStatus());
        assertEquals(1, alertCount("LOW_STOCK", "RESOLVED"));
        var ex = assertThrows(ResponseStatusException.class, () -> alerts.acknowledge(alertId, tenantId, actorId));
        assertEquals(400, ex.getStatusCode().value());
        assertEquals(2, count("SELECT COUNT(*) FROM audit_logs WHERE tenant_id=? AND entity_type='ALERT' AND entity_id=? AND user_id=?", tenantId, alertId, actorId));
    }


    @Test
    void heartbeatTimeoutShouldMarkMachineOfflineAndCreateAlert() {

        prepareHeartbeatTimeout();

        runHeartbeatMonitor();

        var state = monitoring.getMachineMonitoring(
                machineId,
                tenantId
        );

        assertEquals("OFFLINE", state.getConnectionStatus());
        assertEquals("ACTIVE", state.getOperationalStatus());

        assertEquals(
                1,
                alertCount("MACHINE_OFFLINE", "OPEN")
        );
    }

    @Test
    void repeatedHeartbeatTimeoutShouldNotDuplicateAlert() {

        prepareHeartbeatTimeout();

        runHeartbeatMonitor();
        runHeartbeatMonitor();
        runHeartbeatMonitor();

        assertEquals(
                1,
                alertCount("MACHINE_OFFLINE", "OPEN")
        );

        assertEquals(
                "OFFLINE",
                monitoring.getMachineMonitoring(
                        machineId,
                        tenantId
                ).getConnectionStatus()
        );
    }

    @Test
    void recentHeartbeatShouldKeepMachineOnline() {

        monitoring.processHeartbeat(
                new Heartbeat(
                        machineId,
                        identity,
                        Instant.now()
                )
        );

        runHeartbeatMonitor();

        var state = monitoring.getMachineMonitoring(
                machineId,
                tenantId
        );

        assertEquals("ONLINE", state.getConnectionStatus());

        assertEquals(
                0,
                alertCount("MACHINE_OFFLINE", "OPEN")
        );
    }

    @Test
    void heartbeatAfterTimeoutShouldResolveOfflineAlert() {

        prepareHeartbeatTimeout();

        runHeartbeatMonitor();

        assertEquals(
                "OFFLINE",
                monitoring.getMachineMonitoring(
                        machineId,
                        tenantId
                ).getConnectionStatus()
        );

        assertEquals(
                1,
                alertCount("MACHINE_OFFLINE", "OPEN")
        );

        monitoring.processHeartbeat(
                new Heartbeat(
                        machineId,
                        identity,
                        Instant.now()
                )
        );

        var state = monitoring.getMachineMonitoring(
                machineId,
                tenantId
        );

        assertEquals("ONLINE", state.getConnectionStatus());
        assertEquals("ACTIVE", state.getOperationalStatus());

        assertEquals(
                0,
                alertCount("MACHINE_OFFLINE", "OPEN")
        );

        assertEquals(
                1,
                alertCount("MACHINE_OFFLINE", "RESOLVED")
        );
    }

    @Test
    void faultAlertReferencesPersistedDeviceEvent() {

        monitoring.processDeviceFault(
                new DeviceFault(
                        machineId,
                        identity,
                        "PUMP_FAILURE",
                        "Pump motor failure",
                        "ERROR",
                        Instant.now()));

        var row = jdbc.queryForMap(
                """
                        SELECT
                            a.device_event_id,
                            a.severity AS alert_severity,
                            a.status AS alert_status,
                            e.id AS event_id,
                            e.event_type,
                            e.event_code,
                            e.severity AS event_severity,
                            e.machine_id AS event_machine_id
                        FROM alerts a
                        JOIN device_events e
                            ON e.id = a.device_event_id
                        WHERE a.tenant_id = ?
                          AND a.machine_id = ?
                          AND a.alert_type = 'DEVICE_ERROR'
                        """,
                tenantId,
                machineId);

        assertNotNull(row.get("device_event_id"));

        assertEquals(
                row.get("event_id"),
                row.get("device_event_id"));

        assertEquals("FAULT", row.get("event_type"));
        assertEquals("PUMP_FAILURE", row.get("event_code"));

        assertEquals(
                "ERROR",
                row.get("event_severity"));

        assertEquals(
                "ERROR",
                row.get("alert_severity"));

        assertEquals(
                "OPEN",
                row.get("alert_status"));

        assertEquals(
                machineId,
                ((Number) row.get("event_machine_id")).longValue());
    }

    @Test
    void criticalDeviceFaultPreservesCriticalSeverity() {

        monitoring.processDeviceFault(
                new DeviceFault(
                        machineId,
                        identity,
                        "HARDWARE_FAILURE",
                        "Critical hardware failure",
                        "CRITICAL",
                        Instant.now()));

        String eventSeverity = jdbc.queryForObject(
                """
                        SELECT severity
                        FROM device_events
                        WHERE machine_id = ?
                          AND event_code = 'HARDWARE_FAILURE'
                        """,
                String.class,
                machineId);

        String alertSeverity = jdbc.queryForObject(
                """
                        SELECT severity
                        FROM alerts
                        WHERE tenant_id = ?
                          AND machine_id = ?
                          AND alert_type = 'DEVICE_ERROR'
                          AND status = 'OPEN'
                        """,
                String.class,
                tenantId,
                machineId);

        assertEquals("CRITICAL", eventSeverity);
        assertEquals("CRITICAL", alertSeverity);

        assertEquals(
                1,
                alertCount("DEVICE_ERROR", "OPEN"));
    }

    @Test
    void invalidFaultIdentityDoesNotPersistEventOrAlert() {

        monitoring.processDeviceFault(
                new DeviceFault(
                        machineId,
                        "INVALID-DEVICE",
                        "INVALID_IDENTITY_TEST",
                        "Invalid device fault",
                        "ERROR",
                        Instant.now()));

        assertEquals(
                0,
                count(
                        """
                                SELECT COUNT(*)
                                FROM device_events
                                WHERE machine_id = ?
                                """,
                        machineId));

        assertEquals(
                0,
                alertCount("DEVICE_ERROR", "OPEN"));

        var state = monitoring.getMachineMonitoring(
                machineId,
                tenantId);

        assertEquals(
                "OFFLINE",
                state.getConnectionStatus());

        assertEquals(
                "ACTIVE",
                state.getOperationalStatus());

        assertNull(state.getLastPingAt());
    }

    @Test
    void deviceFaultDoesNotChangeMachineOperationalStatus() {

        monitoring.processHeartbeat(
                new Heartbeat(
                        machineId,
                        identity,
                        Instant.now()));

        var before = monitoring.getMachineMonitoring(
                machineId,
                tenantId);

        monitoring.processDeviceFault(
                new DeviceFault(
                        machineId,
                        identity,
                        "PUMP_FAILURE",
                        "Pump motor failure",
                        "ERROR",
                        Instant.now()));

        var after = monitoring.getMachineMonitoring(
                machineId,
                tenantId);

        assertEquals(
                "ONLINE",
                after.getConnectionStatus());

        assertEquals(
                "ACTIVE",
                after.getOperationalStatus());

        assertEquals(
                before.getLastPingAt(),
                after.getLastPingAt());

        assertEquals(
                1,
                alertCount("DEVICE_ERROR", "OPEN"));

        assertVolume("30.00");
    }
    private void prepareHeartbeatTimeout() {

        LocalDateTime oldHeartbeat = LocalDateTime
                .now(ZoneOffset.UTC)
                .minusMinutes(5);

        jdbc.update(
                """
                UPDATE machines
                SET connection_status = 'ONLINE',
                    last_ping_at = ?
                WHERE id = ?
                """,
                oldHeartbeat,
                machineId
        );
    }

    private void runHeartbeatMonitor() {

        // Only allow the scheduler to inspect this test's machine.
        MonitoringLockRepository scopedRepository =
                org.mockito.Mockito.mock(
                        MonitoringLockRepository.class
                );

        org.mockito.Mockito.when(
                scopedRepository.findOnlineMachineIdsTimedOut(
                        org.mockito.ArgumentMatchers.any(
                                LocalDateTime.class
                        )
                )
        ).thenAnswer(invocation -> {

            LocalDateTime cutoff =
                    invocation.getArgument(0);

            return monitoringLockRepository
                    .findOnlineMachineIdsTimedOut(cutoff)
                    .stream()
                    .filter(id -> id.equals(machineId))
                    .toList();
        });

        org.mockito.Mockito.when(
                scopedRepository.findByIdForUpdate(machineId)
        ).thenAnswer(invocation ->
                monitoringLockRepository.findByIdForUpdate(
                        machineId
                )
        );

        org.mockito.Mockito.when(
                scopedRepository.save(
                        org.mockito.ArgumentMatchers.any(
                                Machine.class
                        )
                )
        ).thenAnswer(invocation ->
                monitoringLockRepository.save(
                        invocation.getArgument(0, Machine.class)
                )
        );

        HeartbeatMonitor monitor = new HeartbeatMonitor(
                scopedRepository,
                alerts
        );

        ReflectionTestUtils.setField(
                monitor,
                "offlineThresholdSeconds",
                90L
        );

        new TransactionTemplate(transactionManager)
                .executeWithoutResult(transaction ->
                        monitor.checkOfflineMachines()
                );
    }


    private void prepareLowStock() {
        setStock("5.00", "LOW_STOCK");
        stockAlerts.reconcileSlot(machineId, slotId);
        assertEquals(1, alertCount("LOW_STOCK", "OPEN"));
    }

    private void authenticateInventoryStaff() {
        var principal = new CurrentUserPrincipal(actorId, "monitoring-inventory", tenantId,
                "MON", Set.of("INVENTORY_STAFF"));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_INVENTORY_STAFF"))));
    }

    private CreateRefillRequest refillRequest() {
        var request = new CreateRefillRequest();
        request.setSlotId(slotId);
        request.setVolumeMl(new BigDecimal("20.00"));
        request.setNotes("Monitoring integration test");
        return request;
    }

    private void assertNotFound(org.junit.jupiter.api.function.Executable action) {
        assertEquals(404, assertThrows(ResponseStatusException.class, action).getStatusCode().value());
    }

    private void setStock(String volume, String status) {
        jdbc.update("UPDATE machine_slots SET current_volume_ml=?, status=? WHERE id=?", new BigDecimal(volume), status, slotId);
    }

    private void assertVolume(String expected) {
        var volume = jdbc.queryForObject("SELECT current_volume_ml FROM machine_slots WHERE id=?", BigDecimal.class, slotId);
        assertNotNull(volume);
        assertEquals(0, new BigDecimal(expected).compareTo(volume));
    }

    private int alertCount(String type, String status) {
        return count("SELECT COUNT(*) FROM alerts WHERE tenant_id=? AND alert_type=? AND status=?", tenantId, type, status);
    }

    private int count(String sql, Object... args) {
        return Objects.requireNonNull(jdbc.queryForObject(sql, Integer.class, args));
    }

    private long insert(String table, Object... pairs) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (int i=0; i<pairs.length; i+=2) values.put((String)pairs[i], pairs[i+1]);
        return new SimpleJdbcInsert(jdbc).withTableName(table)
                .usingColumns(values.keySet().toArray(new String[0]))
                .usingGeneratedKeyColumns("id").executeAndReturnKey(values).longValue();
    }
    @Test
    void alertFiltersAndOptionsAreTenantScoped() {
        prepareLowStock();
        var filtered = alerts.searchAlerts(tenantId, AlertStatus.OPEN, machineId, null,
                AlertType.LOW_STOCK, "WARNING", null, Pageable.unpaged());
        assertEquals(1, filtered.getTotalElements());
        assertEquals(0, alerts.searchAlerts(otherTenantId, null, machineId, null,
                null, null, null, Pageable.unpaged()).getTotalElements());
        assertEquals(0, alerts.searchAlerts(tenantId, null, machineId, null,
                AlertType.DEVICE_ERROR, null, null, Pageable.unpaged()).getTotalElements());
        assertTrue(alerts.machineOptions(tenantId).stream().anyMatch(m -> m.machineId().equals(machineId)));
        assertTrue(alerts.machineOptions(otherTenantId).isEmpty());
    }
}
