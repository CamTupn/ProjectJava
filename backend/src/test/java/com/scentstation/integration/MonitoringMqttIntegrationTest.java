package com.scentstation.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;

/** Real broker tests. Run only against a dedicated, idle scentstation_test database. */
@SpringBootTest(properties = {
        "dispense.scheduler.enabled=false",
        "monitoring.scheduler.enabled=false",
        "monitoring.inventory-mismatch-tolerance-ml=15",
        "scentstation.mqtt.enabled=true",
        "scentstation.mqtt.username=scentstation-backend",
        "scentstation.mqtt.client-id=monitoring-live-integration-test"
})
@ActiveProfiles("integration")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@EnabledIfEnvironmentVariable(named = "RUN_INTEGRATION_TESTS", matches = "true")
@EnabledIfEnvironmentVariable(named = "MQTT_INTEGRATION_TEST", matches = "true")
class MonitoringMqttIntegrationTest extends com.scentstation.integration.ContainerDatabaseSupport {

    private static final long MACHINE_ID = 1L;
    private static final String STATUS_TOPIC = "scentstation/1/status";
    private static final String EVENT_TOPIC = "scentstation/1/event";
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

    @Autowired private JdbcTemplate jdbc;
    private MqttClient device;
    private String identity;
    private long tenantId, slotId, sensorBase, eventBase, alertBase;
    private BigDecimal originalVolume;
    private Map<String, Object> machineBefore;
    private List<Map<String, Object>> alertsBefore;
    private boolean snapshotReady;

    @BeforeEach
    void setup() throws Exception {
        assertEquals("scentstation_test", jdbc.queryForObject("SELECT DATABASE()", String.class));
        String password = requiredEnv("MQTT_DEVICE_PASSWORD");
        requiredEnv("MQTT_PASSWORD");
        machineBefore = jdbc.queryForMap("""
                SELECT tenant_id, device_identity, connection_status, operational_status, last_ping_at
                FROM machines WHERE id=?
                """, MACHINE_ID);
        tenantId = ((Number) machineBefore.get("tenant_id")).longValue();
        identity = (String) machineBefore.get("device_identity");
        var slots = jdbc.queryForList("""
                SELECT id, current_volume_ml FROM machine_slots
                WHERE machine_id=? AND product_id IS NOT NULL AND current_volume_ml > 15
                ORDER BY id LIMIT 1
                """, MACHINE_ID);
        assertFalse(slots.isEmpty(), "Machine 1 needs a slot with more than 15 ml");
        slotId = ((Number) slots.get(0).get("id")).longValue();
        originalVolume = (BigDecimal) slots.get(0).get("current_volume_ml");
        sensorBase = maxId("sensor_readings");
        eventBase = maxId("device_events");
        alertBase = maxId("alerts");
        alertsBefore = jdbc.queryForList("""
                SELECT id, status, resolved_at FROM alerts
                WHERE machine_id=? AND alert_type IN ('MACHINE_OFFLINE','DEVICE_ERROR','INVENTORY_MISMATCH')
                AND status IN ('OPEN','ACKNOWLEDGED')
                """, MACHINE_ID);
        snapshotReady = true;
        // Temporarily close existing test alerts, so each scenario starts independently.
        for (var alert : alertsBefore) {
            jdbc.update("UPDATE alerts SET status='RESOLVED', resolved_at=UTC_TIMESTAMP() WHERE id=?", alert.get("id"));
        }
        device = new MqttClient(System.getenv().getOrDefault("MQTT_BROKER_URL", "tcp://127.0.0.1:1883"),
                "monitoring-device-test-" + UUID.randomUUID(), new MemoryPersistence());
        MqttConnectOptions options = new MqttConnectOptions();
        options.setUserName("1");
        options.setPassword(password.toCharArray());
        options.setCleanSession(true);
        options.setAutomaticReconnect(false);
        options.setConnectionTimeout(10);
        options.setMqttVersion(MqttConnectOptions.MQTT_VERSION_3_1_1);
        device.connect(options);
        // Verify subscriber readiness through the database, not merely broker PUBACK.
        jdbc.update("UPDATE machines SET connection_status='OFFLINE', last_ping_at=NULL WHERE id=?", MACHINE_ID);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        while (!"ONLINE".equals(machineStatus()) && System.nanoTime() < deadline) {
            publish(STATUS_TOPIC, envelope("HEARTBEAT"));
            Thread.sleep(300);
        }
        assertEquals("ONLINE", machineStatus(), "Backend subscriber did not process heartbeat");
    }

    @Test
    void heartbeatRestoresConnectionAndResolvesOfflineAlert() throws Exception {
        jdbc.update("""
            UPDATE machines
            SET connection_status = 'OFFLINE',
                last_ping_at = DATE_SUB(
                    UTC_TIMESTAMP(),
                    INTERVAL 120 SECOND
                )
            WHERE id = ?
        """, MACHINE_ID);
        jdbc.update("""
                INSERT INTO alerts(tenant_id,machine_id,alert_type,severity,title,status,triggered_at)
                VALUES (?,?,'MACHINE_OFFLINE','WARNING','MQTT test offline','OPEN',UTC_TIMESTAMP())
                """, tenantId, MACHINE_ID);
        publish(STATUS_TOPIC, envelope("HEARTBEAT"));
        await(() -> "ONLINE".equals(machineStatus()) && count("""
                SELECT COUNT(*) FROM alerts WHERE machine_id=? AND id>?
                AND alert_type='MACHINE_OFFLINE' AND status='RESOLVED' AND resolved_at IS NOT NULL
                """, MACHINE_ID, alertBase) == 1, "Heartbeat recovery");
        assertNotNull(jdbc.queryForObject("SELECT last_ping_at FROM machines WHERE id=?", java.sql.Timestamp.class, MACHINE_ID));
        assertMachineOperationalStatus();
    }

    @Test
    void temperatureTelemetryPersistsWithoutChangingInventory() throws Exception {
        publish(STATUS_TOPIC, telemetry("TEMPERATURE", new BigDecimal("28.5"), "C"));
        await(() -> readingCount("TEMPERATURE") == 1, "Temperature reading");
        var row = jdbc.queryForMap("""
                SELECT slot_id,sensor_value,unit FROM sensor_readings
                WHERE machine_id=? AND id>? AND sensor_type='TEMPERATURE'
                """, MACHINE_ID, sensorBase);
        assertEquals(slotId, ((Number) row.get("slot_id")).longValue());
        assertEquals(0, new BigDecimal("28.5").compareTo((BigDecimal) row.get("sensor_value")));
        assertEquals("C", row.get("unit"));
        assertEquals(0, activeAlerts("INVENTORY_MISMATCH"));
        assertVolume();
    }

    @Test
    void liquidLevelCreatesOneMismatchWithoutOverwritingInventory() throws Exception {
        for (int i = 0; i < 3; i++) {
            publish(STATUS_TOPIC, telemetry("LIQUID_LEVEL", BigDecimal.ZERO, "ml"));
        }
        await(() -> readingCount("LIQUID_LEVEL") >= 3 && activeAlerts("INVENTORY_MISMATCH") == 1,
                "Liquid level mismatch");
        assertEquals(3, readingCount("LIQUID_LEVEL"));
        assertEquals(1, activeAlerts("INVENTORY_MISMATCH"));
        assertEquals(1, count("""
                SELECT COUNT(*) FROM alerts WHERE machine_id=? AND slot_id=? AND id>?
                AND alert_type='INVENTORY_MISMATCH' AND status='OPEN'
                """, MACHINE_ID, slotId, alertBase));
        assertVolume();
    }

    @Test
    void errorFaultPersistsEventAndKeepsFirstEventOnDuplicates() throws Exception {
        String code = "MQTT_ERROR_" + UUID.randomUUID();
        publish(EVENT_TOPIC, fault(code, "ERROR"));
        await(() -> faultCount(code) >= 1 && activeAlerts("DEVICE_ERROR") == 1, "First fault");
        long firstId = jdbc.queryForObject("SELECT MIN(id) FROM device_events WHERE machine_id=? AND event_code=?", Long.class, MACHINE_ID, code);
        assertFaultLink(firstId, code, "ERROR");
        for (int i = 0; i < 3; i++) publish(EVENT_TOPIC, fault(code, "ERROR"));
        await(() -> faultCount(code) >= 4, "Repeated faults");
        assertEquals(4, faultCount(code));
        assertEquals(1, activeAlerts("DEVICE_ERROR"));
        assertFaultLink(firstId, code, "ERROR");
        assertMachineOperationalStatus();
        assertVolume();
    }

    @Test
    void criticalFaultPreservesCriticalSeverity() throws Exception {
        String code = "MQTT_CRITICAL_" + UUID.randomUUID();
        publish(EVENT_TOPIC, fault(code, "CRITICAL"));
        await(() -> faultCount(code) >= 1 && activeAlerts("DEVICE_ERROR") == 1, "Critical fault");
        assertEquals(1, faultCount(code));
        long id = jdbc.queryForObject("SELECT id FROM device_events WHERE machine_id=? AND event_code=?", Long.class, MACHINE_ID, code);
        assertFaultLink(id, code, "CRITICAL");
    }

    @Test
    void wrongIdentityIsRejectedWhileValidMessageIsProcessed() throws Exception {
        String bad = "MQTT_INVALID_" + UUID.randomUUID();
        String good = "MQTT_VALID_" + UUID.randomUUID();
        ObjectNode invalid = fault(bad, "ERROR");
        invalid.put("deviceIdentity", "INVALID-DEVICE");
        publish(EVENT_TOPIC, invalid);
        // Same client/topic, QoS 1; valid message is a processing barrier.
        publish(EVENT_TOPIC, fault(good, "ERROR"));
        await(() -> faultCount(good) >= 1 && activeAlerts("DEVICE_ERROR") == 1, "Valid fault after invalid identity");
        assertEquals(0, faultCount(bad));
        assertEquals(1, faultCount(good));
        assertEquals(1, activeAlerts("DEVICE_ERROR"));
        long id = jdbc.queryForObject("SELECT id FROM device_events WHERE machine_id=? AND event_code=?", Long.class, MACHINE_ID, good);
        assertFaultLink(id, good, "ERROR");
    }

    private void assertFaultLink(long eventId, String code, String severity) {
        var row = jdbc.queryForMap("""
                SELECT a.device_event_id,a.severity AS alert_severity,a.status,
                       e.event_type,e.event_code,e.severity AS event_severity
                FROM alerts a JOIN device_events e ON e.id=a.device_event_id
                WHERE a.machine_id=? AND a.tenant_id=? AND a.id>? AND a.alert_type='DEVICE_ERROR'
                AND a.status IN ('OPEN','ACKNOWLEDGED') AND e.machine_id=a.machine_id
                """, MACHINE_ID, tenantId, alertBase);
        assertEquals(eventId, ((Number) row.get("device_event_id")).longValue());
        assertEquals(code, row.get("event_code"));
        assertEquals("FAULT", row.get("event_type"));
        assertEquals(severity, row.get("alert_severity"));
        assertEquals(severity, row.get("event_severity"));
        assertEquals("OPEN", row.get("status"));
    }

    private ObjectNode envelope(String type) {
        ObjectNode json = mapper.createObjectNode();
        json.put("type", type);
        json.put("machineId", MACHINE_ID);
        json.put("deviceIdentity", identity);
        json.put("timestamp", Instant.now().toString());
        return json;
    }

    private ObjectNode telemetry(String type, BigDecimal value, String unit) {
        ObjectNode json = envelope("TELEMETRY");
        json.put("slotId", slotId);
        json.put("sensorType", type);
        json.put("sensorValue", value);
        json.put("unit", unit);
        return json;
    }

    private ObjectNode fault(String code, String severity) {
        ObjectNode json = envelope("DEVICE_FAULT");
        json.put("eventCode", code);
        json.put("severity", severity);
        json.put("message", "Monitoring MQTT integration test");
        return json;
    }

    private void publish(String topic, ObjectNode json) throws Exception {
        MqttMessage msg = new MqttMessage(mapper.writeValueAsBytes(json));
        msg.setQos(1);
        msg.setRetained(false);
        device.publish(topic, msg);
    }

    private static String requiredEnv(String key) {
        String value = System.getenv(key);
        assertTrue(value != null && !value.isBlank(), key + " is required");
        return value;
    }

    private void await(BooleanSupplier condition, String label) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        while (System.nanoTime() < deadline) {
            if (condition.getAsBoolean()) return;
            Thread.sleep(100);
        }
        assertTrue(condition.getAsBoolean(), label + " timed out");
    }

    private int count(String sql, Object... args) {
        return jdbc.queryForObject(sql, Integer.class, args);
    }
    private long maxId(String table) {
        return jdbc.queryForObject("SELECT COALESCE(MAX(id),0) FROM " + table + " WHERE machine_id=?", Long.class, MACHINE_ID);
    }
    private int readingCount(String type) {
        return count("SELECT COUNT(*) FROM sensor_readings WHERE machine_id=? AND id>? AND sensor_type=?", MACHINE_ID, sensorBase, type);
    }
    private int faultCount(String code) {
        return count("SELECT COUNT(*) FROM device_events WHERE machine_id=? AND id>? AND event_type='FAULT' AND event_code=?", MACHINE_ID, eventBase, code);
    }
    private int activeAlerts(String type) {
        return count("SELECT COUNT(*) FROM alerts WHERE machine_id=? AND alert_type=? AND status IN ('OPEN','ACKNOWLEDGED')", MACHINE_ID, type);
    }
    private String machineStatus() {
        return jdbc.queryForObject("SELECT connection_status FROM machines WHERE id=?", String.class, MACHINE_ID);
    }
    private void assertMachineOperationalStatus() {
        assertEquals(machineBefore.get("operational_status"), jdbc.queryForObject("SELECT operational_status FROM machines WHERE id=?", String.class, MACHINE_ID));
    }
    private void assertVolume() {
        assertEquals(0, originalVolume.compareTo(jdbc.queryForObject("SELECT current_volume_ml FROM machine_slots WHERE id=?", BigDecimal.class, slotId)));
    }

    @AfterEach
    void cleanup() throws Exception {
        try {
            if (device != null) {
                try { if (device.isConnected()) device.disconnect(); }
                finally { device.close(); }
            }
        } finally {
            if (snapshotReady) {
                // Only new rows for the dedicated test machine, in foreign-key order.
                jdbc.update("DELETE FROM alerts WHERE machine_id=? AND id>?", MACHINE_ID, alertBase);
                jdbc.update("DELETE FROM sensor_readings WHERE machine_id=? AND id>?", MACHINE_ID, sensorBase);
                jdbc.update("DELETE FROM device_events WHERE machine_id=? AND id>?", MACHINE_ID, eventBase);
                for (var alert : alertsBefore) {
                    jdbc.update("UPDATE alerts SET status=?, resolved_at=? WHERE id=?", alert.get("status"), alert.get("resolved_at"), alert.get("id"));
                }
                jdbc.update("UPDATE machines SET connection_status=?, last_ping_at=? WHERE id=?", machineBefore.get("connection_status"), machineBefore.get("last_ping_at"), MACHINE_ID);
            }
        }
    }
}
