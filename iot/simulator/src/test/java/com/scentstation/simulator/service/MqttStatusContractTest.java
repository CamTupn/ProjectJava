package com.scentstation.simulator.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.scentstation.simulator.config.SimulatorConfig;
import com.scentstation.simulator.model.SimulationScenario;
import com.scentstation.simulator.model.SlotState;
import com.scentstation.simulator.mqtt.SimulatorMqttPublisher;
import com.scentstation.simulator.persistence.SlotStateRepository;
import com.scentstation.simulator.persistence.SqliteDatabaseManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class MqttStatusContractTest {

    @TempDir
    Path tempDir;

    private SimulatorConfig config;
    private SlotStateRepository slotRepository;

    private final ObjectMapper mapper = new ObjectMapper();

    private List<String> publishedStatus;

    private AtomicReference<SimulationScenario> scenario;

    private HeartbeatService heartbeatService;
    private TelemetryService telemetryService;

    private boolean connected;

    @BeforeEach
    void setUp() {
        config = new SimulatorConfig();
        config.setMachineId("1");
        config.setDeviceIdentity("scent-device-0001");

        connected = true;

        scenario = new AtomicReference<>(
                SimulationScenario.NORMAL
        );

        publishedStatus = new ArrayList<>();

        SqliteDatabaseManager dbManager =
                new SqliteDatabaseManager(
                        tempDir.resolve("mqtt-contract-test.db")
                );

        slotRepository = new SlotStateRepository(dbManager);

        slotRepository.save(new SlotState(
                "1",
                "1",
                "Citrus Morning",
                new BigDecimal("77.72"),
                new BigDecimal("100.00"),
                "READY",
                Instant.now()
        ));

        slotRepository.save(new SlotState(
                "2",
                "1",
                "Ocean Breeze",
                new BigDecimal("65.00"),
                new BigDecimal("100.00"),
                "READY",
                Instant.now()
        ));

        SimulatorMqttPublisher publisher =
                new SimulatorMqttPublisher() {

            @Override
            public void publishStatus(String jsonPayload) {
                publishedStatus.add(jsonPayload);
            }

            @Override
            public void publishEvent(String jsonPayload) {
                fail("Unexpected event publication");
            }

            @Override
            public boolean isConnected() {
                return connected;
            }
        };

        heartbeatService = new HeartbeatService(
                config,
                publisher,
                scenario::get,
                msg -> {}
        );

        telemetryService = new TelemetryService(
                config,
                publisher,
                slotRepository,
                scenario::get,
                msg -> {}
        );
    }

    private JsonNode readPayload(int index)
            throws Exception {

        return mapper.readTree(
                publishedStatus.get(index)
        );
    }

    private void assertCommonFields(
            JsonNode payload,
            String expectedType
    ) {
        assertEquals(
                expectedType,
                payload.path("type").asText()
        );

        assertTrue(
                payload.path("machineId").isIntegralNumber()
        );

        assertEquals(
                1L,
                payload.path("machineId").asLong()
        );

        assertEquals(
                "scent-device-0001",
                payload.path("deviceIdentity").asText()
        );

        assertTrue(
                payload.path("timestamp").isTextual()
        );

        assertDoesNotThrow(() ->
                Instant.parse(
                        payload.path("timestamp").asText()
                )
        );
    }

    @Test
    void heartbeatShouldMatchBackendContract()
            throws Exception {

        assertTrue(
                heartbeatService.publishHeartbeatOnce()
        );

        assertEquals(1, publishedStatus.size());

        JsonNode payload = readPayload(0);

        assertCommonFields(payload, "HEARTBEAT");

        assertEquals(
                "ONLINE",
                payload.path("status").asText()
        );

        assertEquals(
                config.getFirmwareVersion(),
                payload.path("firmwareVersion").asText()
        );
    }

    @Test
    void deviceErrorHeartbeatShouldReportFault()
            throws Exception {

        scenario.set(SimulationScenario.DEVICE_ERROR);

        assertTrue(
                heartbeatService.publishHeartbeatOnce()
        );

        assertEquals(1, publishedStatus.size());

        JsonNode payload = readPayload(0);

        assertCommonFields(payload, "HEARTBEAT");

        assertEquals(
                "FAULT",
                payload.path("status").asText()
        );
    }

    @Test
    void telemetryShouldPublishTemperatureAndLiquidLevels()
            throws Exception {

        assertTrue(
                telemetryService.publishTelemetryOnce()
        );

        assertEquals(3, publishedStatus.size());

        JsonNode temperature = readPayload(0);

        assertCommonFields(temperature, "TELEMETRY");

        assertEquals(
                "TEMPERATURE",
                temperature.path("sensorType").asText()
        );

        assertTrue(
                temperature.path("sensorValue").isNumber()
        );

        assertEquals(
                24.5,
                temperature.path("sensorValue").asDouble(),
                0.001
        );

        assertEquals(
                "C",
                temperature.path("unit").asText()
        );

        assertFalse(temperature.has("slotId"));

        List<Long> receivedSlotIds = new ArrayList<>();

        for (int i = 1; i < publishedStatus.size(); i++) {

            JsonNode liquid = readPayload(i);

            assertCommonFields(liquid, "TELEMETRY");

            assertEquals(
                    "LIQUID_LEVEL",
                    liquid.path("sensorType").asText()
            );

            assertTrue(
                    liquid.path("slotId").isIntegralNumber()
            );

            assertTrue(
                    liquid.path("sensorValue").isNumber()
            );

            assertEquals(
                    "ml",
                    liquid.path("unit").asText()
            );

            long slotId = liquid.path("slotId").asLong();

            receivedSlotIds.add(slotId);

            if (slotId == 1L) {
                assertEquals(
                        77.72,
                        liquid.path("sensorValue").asDouble(),
                        0.001
                );

            } else if (slotId == 2L) {
                assertEquals(
                        65.00,
                        liquid.path("sensorValue").asDouble(),
                        0.001
                );

            } else {
                fail("Unexpected slotId: " + slotId);
            }
        }

        assertTrue(receivedSlotIds.containsAll(
                List.of(1L, 2L)
        ));
    }

    @Test
    void offlineScenarioShouldSuppressStatusMessages() {

        scenario.set(SimulationScenario.OFFLINE);

        assertFalse(
                heartbeatService.publishHeartbeatOnce()
        );

        assertFalse(
                telemetryService.publishTelemetryOnce()
        );

        assertTrue(publishedStatus.isEmpty());
    }

    @Test
    void disconnectedPublisherShouldNotSendStatusMessages() {

        connected = false;

        assertFalse(
                heartbeatService.publishHeartbeatOnce()
        );

        assertFalse(
                telemetryService.publishTelemetryOnce()
        );

        assertTrue(publishedStatus.isEmpty());
    }

    @Test
    void invalidMachineIdShouldNotPublishStatusMessages() {

        config.setMachineId("simulator-001");

        assertFalse(
                heartbeatService.publishHeartbeatOnce()
        );

        assertFalse(
                telemetryService.publishTelemetryOnce()
        );

        assertTrue(publishedStatus.isEmpty());
    }
}
