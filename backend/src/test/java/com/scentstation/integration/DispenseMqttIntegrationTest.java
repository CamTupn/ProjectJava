package com.scentstation.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import com.scentstation.contract.CommandView;
import com.scentstation.contract.DispenseRequest;
import com.scentstation.entity.DispenseCommand;
import com.scentstation.mqtt.DispenseMqttPublisher;
import com.scentstation.service.DispenseService;

import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.annotation.DirtiesContext;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "dispense.scheduler.enabled=false",
        "monitoring.scheduler.enabled=false",
        "scentstation.mqtt.enabled=true",
        "scentstation.mqtt.username=scentstation-backend",
        "scentstation.mqtt.client-id=dispense-live-integration-test"
})
@ActiveProfiles("integration")
@DirtiesContext(
        classMode = DirtiesContext.ClassMode.AFTER_CLASS
)
@EnabledIfEnvironmentVariable(
        named = "RUN_INTEGRATION_TESTS",
        matches = "true"
)
@EnabledIfEnvironmentVariable(
        named = "MQTT_INTEGRATION_TEST",
        matches = "true"
)
class DispenseMqttIntegrationTest extends com.scentstation.integration.ContainerDatabaseSupport {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private DispenseService service;

    @Autowired
    private DispenseMqttPublisher publisher;

    private final ObjectMapper mapper =
            new ObjectMapper().findAndRegisterModules();

    private final BlockingQueue<MqttMessage> messages =
            new ArrayBlockingQueue<>(20);

    private static final long MACHINE_ID = 1L;

    private static final String COMMAND_TOPIC =
            "scentstation/1/command";

    private static final String EVENT_TOPIC =
            "scentstation/1/event";

    private MqttClient deviceClient;

    private Long orderId;
    private Long commandId;
    private Long slotId;
    private Long productId;
    private Long tenantId;

    private String productName;
    private String deviceIdentity;

    private BigDecimal price;
    private BigDecimal volume;

    private Map<String, Object> machineBefore;
    private Map<String, Object> slotBefore;

    @BeforeEach
    void setUp() throws Exception {

        assertEquals(
                "scentstation_test",
                jdbc.queryForObject(
                        "SELECT DATABASE()",
                        String.class
                )
        );

        String devicePassword =
                System.getenv("MQTT_DEVICE_PASSWORD");

        assertNotNull(
                devicePassword,
                "MQTT_DEVICE_PASSWORD is required"
        );

        assertNotNull(
                System.getenv("MQTT_PASSWORD"),
                "MQTT_PASSWORD is required"
        );

        // Snapshot machine state before preparing test data.
        machineBefore = jdbc.queryForMap("""
                        SELECT connection_status, last_ping_at
                        FROM machines
                        WHERE id = ?
                        """, MACHINE_ID);

        // Prepare machine connectivity for dispense testing.
        jdbc.update("""
                        UPDATE machines
                        SET connection_status = 'ONLINE',
                            last_ping_at = UTC_TIMESTAMP()
                        WHERE id = ?
                        """, MACHINE_ID);

        var candidates = jdbc.queryForList("""
                SELECT
                    m.tenant_id,
                    m.device_identity,
                    s.id AS slot_id,
                    p.id AS product_id,
                    p.name AS product_name,
                    p.price,
                    p.volume_per_spray_ml
                FROM machines m
                JOIN machine_slots s
                    ON s.machine_id = m.id
                JOIN products p
                    ON p.id = s.product_id
                WHERE m.id = ?
                  AND m.connection_status = 'ONLINE'
                  AND m.operational_status = 'ACTIVE'
                  AND s.status IN (
                      'AVAILABLE', 'LOW_STOCK'
                  )
                  AND p.status = 'ACTIVE'
                  AND p.tenant_id = m.tenant_id
                  AND p.volume_per_spray_ml > 0
                  AND s.current_volume_ml
                      >= p.volume_per_spray_ml
                  AND NOT EXISTS (
                      SELECT 1
                      FROM dispense_commands dc
                      WHERE dc.slot_id = s.id
                        AND dc.status IN (
                            'PENDING',
                            'SENT',
                            'ACKNOWLEDGED',
                            'UNCERTAIN'
                        )
                  )
                ORDER BY s.id
                LIMIT 1
                """, MACHINE_ID);

        assertFalse(
                candidates.isEmpty(),
                "Machine 1 has no eligible slot"
        );

        Map<String, Object> row = candidates.get(0);

        tenantId = ((Number) row.get("tenant_id")).longValue();

        slotId = ((Number) row.get("slot_id")).longValue();

        slotBefore = jdbc.queryForMap("""
                SELECT current_volume_ml, status
                FROM machine_slots
                WHERE id = ?
                """, slotId);

        productId = ((Number) row.get("product_id")).longValue();

        productName = (String) row.get("product_name");

        deviceIdentity = (String) row.get("device_identity");

        price = (BigDecimal) row.get("price");

        volume = (BigDecimal) row.get("volume_per_spray_ml");

        String brokerUrl = System.getenv()
                .getOrDefault(
                        "MQTT_BROKER_URL",
                        "tcp://127.0.0.1:1883"
                );

        deviceClient = new MqttClient(
                brokerUrl,
                "dispense-device-test-" + UUID.randomUUID(),
                new MemoryPersistence()
        );

        MqttConnectOptions options =
                new MqttConnectOptions();

        options.setUserName("1");
        options.setPassword(devicePassword.toCharArray());
        options.setCleanSession(true);
        options.setAutomaticReconnect(false);
        options.setConnectionTimeout(10);

        options.setMqttVersion(
                MqttConnectOptions.MQTT_VERSION_3_1_1
        );

        deviceClient.connect(options);

        deviceClient.subscribe(
                COMMAND_TOPIC,
                1,
                (topic, message) -> messages.offer(message)
        );
    }

    private Long createPaidOrder() {

        KeyHolder keyHolder =
                new GeneratedKeyHolder();

        jdbc.update(connection -> {

            PreparedStatement ps =
                    connection.prepareStatement("""
                            INSERT INTO orders (
                                tenant_id,
                                machine_id,
                                slot_id,
                                product_id,
                                product_name_snapshot,
                                unit_price,
                                currency,
                                status,
                                expires_at
                            )
                            VALUES (
                                ?, ?, ?, ?, ?, ?,
                                'VND',
                                'PAID',
                                DATE_ADD(
                                    UTC_TIMESTAMP(),
                                    INTERVAL 5 MINUTE
                                )
                            )
                            """,
                            Statement.RETURN_GENERATED_KEYS
                    );

            ps.setLong(1, tenantId);
            ps.setLong(2, MACHINE_ID);
            ps.setLong(3, slotId);
            ps.setLong(4, productId);
            ps.setString(5, productName);
            ps.setBigDecimal(6, price);

            return ps;

        }, keyHolder);

        assertNotNull(keyHolder.getKey());

        orderId = keyHolder.getKey().longValue();

        return orderId;
    }

    private String commandStatus() {

        return jdbc.queryForObject("""
                SELECT status
                FROM dispense_commands
                WHERE id = ?
                """,
                String.class,
                commandId
        );
    }

    private int executionCount() {

        return jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM dispense_executions
                WHERE command_id = ?
                """,
                Integer.class,
                commandId
        );
    }

    private String executionStatus() {

        return jdbc.queryForObject("""
                SELECT execution_status
                FROM dispense_executions
                WHERE command_id = ?
                """,
                String.class,
                commandId
        );
    }

    private void awaitStatus(String expected)
            throws InterruptedException {

        long deadline =
                System.nanoTime()
                        + TimeUnit.SECONDS.toNanos(15);

        while (System.nanoTime() < deadline) {

            if (expected.equals(commandStatus())) {
                return;
            }

            Thread.sleep(100);
        }

        assertEquals(
                expected,
                commandStatus(),
                "Command did not reach expected status"
        );
    }

    private ObjectNode event(
            String type,
            String commandToken
    ) {

        ObjectNode json = mapper.createObjectNode();

        json.put("type", type);
        json.put("commandId", commandToken);
        json.put("machineId", MACHINE_ID);
        json.put("deviceIdentity", deviceIdentity);
        json.put("timestamp", Instant.now().toString());

        return json;
    }

    private void publishEvent(ObjectNode json)
            throws Exception {

        MqttMessage message = new MqttMessage(
                mapper.writeValueAsBytes(json)
        );

        message.setQos(1);
        message.setRetained(false);

        deviceClient.publish(EVENT_TOPIC, message);
    }

    private String dispatchCommand() throws Exception {

        createPaidOrder();

        CommandView view = service.createCommand(
                new DispenseRequest(
                        orderId,
                        MACHINE_ID,
                        slotId,
                        volume
                )
        );

        commandId = view.commandId();

        assertEquals("PENDING", view.status());
        assertEquals("PENDING", commandStatus());

        jdbc.update("""
                UPDATE orders
                SET status = 'DISPENSING'
                WHERE id = ?
                """, orderId);

        DispenseCommand claimed =
                service.claimForDispatch(commandId);

        assertNotNull(claimed);

        assertEquals("SENT", commandStatus());

        publisher.publish(claimed);

        JsonNode received = null;

        long deadline = System.nanoTime()
                + TimeUnit.SECONDS.toNanos(10);

        while (System.nanoTime() < deadline) {

            MqttMessage message = messages.poll(
                    200,
                    TimeUnit.MILLISECONDS
            );

            if (message == null) {
                continue;
            }

            JsonNode json = mapper.readTree(
                    message.getPayload()
            );

            if (view.commandToken().equals(
                    json.path("commandId").asText()
            )) {

                assertEquals(1, message.getQos());
                assertFalse(message.isRetained());

                received = json;
                break;
            }
        }

        assertNotNull(
                received,
                "Device did not receive dispense command"
        );

        assertEquals(
                "DISPENSE_COMMAND",
                received.path("type").asText()
        );

        assertEquals(
                MACHINE_ID,
                received.path("machineId").asLong()
        );

        assertEquals(
                deviceIdentity,
                received.path("deviceIdentity").asText()
        );

        assertEquals(
                slotId.longValue(),
                received.path("slotId").asLong()
        );

        assertEquals(
                0,
                volume.compareTo(
                        received.get("volumeMl").decimalValue()
                )
        );

        assertNotNull(
                Instant.parse(
                        received.path("timestamp").asText()
                )
        );

        System.out.println(
                "MQTT COMMAND RECEIVED: " + received
        );

        return view.commandToken();
    }

    private void acknowledge(String commandToken)
            throws Exception {

        ObjectNode ack = event(
                "DISPENSE_ACK",
                commandToken
        );

        publishEvent(ack);

        awaitStatus("ACKNOWLEDGED");

        System.out.println(
                "MQTT ACK PROCESSED: " + commandToken
        );
    }

    @Test
    void shouldCompleteSuccessfulDispenseThroughRealMqtt()
            throws Exception {

        String token = dispatchCommand();

        acknowledge(token);

        ObjectNode result = event(
                "DISPENSE_RESULT",
                token
        );

        result.put("status", "SUCCESS");
        result.put("volumeDispensedMl", volume);

        publishEvent(result);

        awaitStatus("SUCCESS");

        assertEquals(1, executionCount());
        assertEquals("SUCCESS", executionStatus());

        System.out.println(
                "LIVE MQTT DISPENSE SUCCESS PASSED"
        );
    }

    @Test
    void shouldIgnoreDuplicateResultThroughRealMqtt()
            throws Exception {

        String token = dispatchCommand();

        acknowledge(token);

        ObjectNode result = event(
                "DISPENSE_RESULT",
                token
        );

        result.put("status", "SUCCESS");
        result.put("volumeDispensedMl", volume);

        publishEvent(result);

        awaitStatus("SUCCESS");

        assertEquals(1, executionCount());

        // Simulate repeated MQTT delivery.
        for (int i = 0; i < 3; i++) {

            result.put(
                    "timestamp",
                    Instant.now().toString()
            );

            publishEvent(result);
        }

        // Observation window for asynchronous processing.
        long deadline = System.nanoTime()
                + TimeUnit.SECONDS.toNanos(3);

        while (System.nanoTime() < deadline) {

            assertEquals(1, executionCount());
            assertEquals("SUCCESS", commandStatus());

            Thread.sleep(100);
        }

        assertEquals("SUCCESS", executionStatus());

        System.out.println(
                "LIVE MQTT DUPLICATE RESULT PASSED"
        );
    }

    @Test
    void shouldRecordFailedDispenseThroughRealMqtt()
            throws Exception {

        String token = dispatchCommand();

        acknowledge(token);

        ObjectNode result = event(
                "DISPENSE_RESULT",
                token
        );

        result.put("status", "FAILED");

        result.put(
                "volumeDispensedMl",
                BigDecimal.ZERO
        );

        result.put("errorCode", "PUMP_ERROR");

        publishEvent(result);

        awaitStatus("FAILED");

        assertEquals(1, executionCount());
        assertEquals("FAILED", executionStatus());

        System.out.println(
                "LIVE MQTT DISPENSE FAILURE PASSED"
        );
    }

    @AfterEach
    void cleanUp() throws Exception {
            try {
                if (deviceClient != null) {
                    try {
                        if (deviceClient.isConnected()) {
                                deviceClient.disconnect();
                        }
                    } finally {
                        deviceClient.close();
                    }
                }
            } finally {
                    if (orderId != null) {
                        jdbc.update("""
                            DELETE FROM inventory_transactions
                            WHERE execution_id IN (
                            SELECT id
                            FROM dispense_executions
                            WHERE command_id IN (
                            SELECT id
                            FROM dispense_commands
                            WHERE order_id = ?
                            )
                            )
                            """, orderId);
                        jdbc.update("""
                            DELETE FROM dispense_executions
                            WHERE command_id IN (
                            SELECT id
                            FROM dispense_commands
                            WHERE order_id = ?
                            )
                            """, orderId);
                        jdbc.update("""
                            DELETE FROM dispense_commands
                            WHERE order_id = ?
                            """, orderId);

                        jdbc.update("""
                            DELETE FROM orders
                            WHERE id = ?
                            """, orderId);
                    }

                        if (slotId != null && slotBefore != null) {
                                jdbc.update("""
                                UPDATE machine_slots
                                SET current_volume_ml = ?,
                                        status = ?
                                WHERE id = ?
                                """,
                                slotBefore.get("current_volume_ml"),
                                slotBefore.get("status"),
                                slotId
                                );
                        }
                        if (machineBefore != null) {
                                jdbc.update("""
                                        UPDATE machines
                                        SET connection_status = ?,
                                                last_ping_at = ?
                                        WHERE id = ?
                                        """,
                                        machineBefore.get("connection_status"),
                                        machineBefore.get("last_ping_at"),
                                        MACHINE_ID);
                                }
                    messages.clear();
            }
    }
}
