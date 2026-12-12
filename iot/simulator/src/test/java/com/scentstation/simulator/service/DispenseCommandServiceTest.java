package com.scentstation.simulator.service;

import com.scentstation.simulator.config.SimulatorConfig;
import com.scentstation.simulator.model.*;
import com.scentstation.simulator.mqtt.SimulatorMqttPublisher;
import com.scentstation.simulator.persistence.ProcessedCommandRepository;
import com.scentstation.simulator.persistence.SlotStateRepository;
import com.scentstation.simulator.persistence.SqliteDatabaseManager;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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

class DispenseCommandServiceTest {

    @TempDir
    Path tempDir;

    private SimulatorConfig config;
    private SlotStateRepository slotRepository;
    private ProcessedCommandRepository commandRepository;
    private AtomicReference<SimulationScenario> scenario;
    private List<String> publishedStatus;
    private List<String> publishedEvents;
    private DispenseCommandService service;

    @BeforeEach
    void setUp() {
        config = new SimulatorConfig();
        config.setMachineId("1");
        config.setDeviceIdentity("esp32-01");
        config.setDispenseDurationMs(0L);

        SqliteDatabaseManager dbManager = new SqliteDatabaseManager(tempDir.resolve("service-test.db"));
        slotRepository = new SlotStateRepository(dbManager);
        commandRepository = new ProcessedCommandRepository(dbManager, slotRepository);
        scenario = new AtomicReference<>(SimulationScenario.NORMAL);

        publishedStatus = new ArrayList<>();
        publishedEvents = new ArrayList<>();

        SimulatorMqttPublisher fakePublisher = new SimulatorMqttPublisher() {
            @Override
            public void publishStatus(String jsonPayload) {
                publishedStatus.add(jsonPayload);
            }

            @Override
            public void publishEvent(String jsonPayload) {
                publishedEvents.add(jsonPayload);
            }

            @Override
            public boolean isConnected() {
                return true;
            }
        };

        slotRepository.save(new SlotState(
                "101", "1", "Bleu",
                new BigDecimal("50.00"), new BigDecimal("100.00"), "READY", Instant.now()
        ));

        service = new DispenseCommandService(
                config,
                fakePublisher,
                slotRepository,
                commandRepository,
                scenario::get,
                msg -> {},
                null
        );
    }

    private DispenseCommand buildCmd(String cmdId, String slotId, String vol) {
        return new DispenseCommand(
                cmdId, "1", "esp32-01", "DISPENSE",
                slotId, "ORD-1", new BigDecimal(vol), 0, Instant.now().plusSeconds(60)
        );
    }

    @Test
    void normalScenarioShouldReturnSuccessAndDeductVolumeOnce() {
        DispenseCommand cmd = buildCmd("cmd-normal-1", "101", "3.00");

        ProcessedCommand first = service.processCommand(cmd);
        assertEquals(CommandStatus.DONE, first.status());
        assertEquals("SUCCESS", first.result());
        assertEquals(0, new BigDecimal("3.00").compareTo(first.volumeDispensedMl()));
        assertEquals(2, publishedEvents.size());
        assertTrue(publishedEvents.get(0).contains("\"DISPENSE_ACK\""));
        assertTrue(publishedEvents.get(1).contains("\"SUCCESS\""));

        SlotState slotAfterFirst = slotRepository.findByMachineIdAndSlotId("1", "101").orElseThrow();
        assertEquals(0, new BigDecimal("47.00").compareTo(slotAfterFirst.getRemainingMl()));

        // Duplicate command must NOT dispense or deduct fluid a second time
        ProcessedCommand duplicate = service.processCommand(cmd);
        assertEquals("SUCCESS", duplicate.result());
        SlotState slotAfterDuplicate = slotRepository.findByMachineIdAndSlotId("1", "101").orElseThrow();
        assertEquals(0, new BigDecimal("47.00").compareTo(slotAfterDuplicate.getRemainingMl()));
    }

    @Test
    void deviceErrorScenarioShouldReturnFailedWithoutDeductingVolume() {
        scenario.set(SimulationScenario.DEVICE_ERROR);
        ProcessedCommand res = service.processCommand(buildCmd("cmd-err-1", "101", "2.00"));

        assertEquals(CommandStatus.DONE, res.status());
        assertEquals("FAILED", res.result());
        assertEquals("DEVICE_ERROR", res.errorCode());
        assertTrue(publishedEvents.stream().anyMatch(e -> e.contains("\"DEVICE_FAULT\"")));
        assertTrue(publishedEvents.stream().anyMatch(e -> e.contains("\"DEVICE_ERROR\"")));

        SlotState slot = slotRepository.findByMachineIdAndSlotId("1", "101").orElseThrow();
        assertEquals(0, new BigDecimal("50.00").compareTo(slot.getRemainingMl()));
    }

    @Test
    void emptyCartridgeShouldReturnFailedWithoutDeduction() {
        assertInsufficientFluid("0.00");
    }

    @Test
    void insufficientNonzeroVolumeShouldReturnFailedWithoutDeduction() {
        assertInsufficientFluid("0.10");
    }

    private void assertInsufficientFluid(String remaining) {
        BigDecimal volume = new BigDecimal(remaining);
        SlotState slot = slotRepository.findByMachineIdAndSlotId("1", "101").orElseThrow();
        slot.setRemainingMl(volume);
        slotRepository.save(slot);
        ProcessedCommand res = service.processCommand(buildCmd("cmd-empty-1", "101", "0.12"));

        assertEquals(CommandStatus.DONE, res.status());
        assertEquals("FAILED", res.result());
        assertEquals("EMPTY_SLOT", res.errorCode());
        assertEquals(0, BigDecimal.ZERO.compareTo(res.volumeDispensedMl()));
        assertEquals(2, publishedEvents.size());
        assertTrue(publishedEvents.get(0).contains("DISPENSE_ACK"));
        assertTrue(publishedEvents.get(1).contains("EMPTY_SLOT"));
        assertEquals(0, volume.compareTo(slotRepository.findByMachineIdAndSlotId("1", "101").orElseThrow().getRemainingMl()));
    }

    @Test
    void nonExistentSlotShouldReturnFailed() {
        ProcessedCommand res = service.processCommand(buildCmd("cmd-noslot-1", "102", "2.00"));
        assertEquals("FAILED", res.result());
        assertEquals("SLOT_NOT_FOUND", res.errorCode());
    }

    @Test
    void timeoutBeforeDispenseRecordsZeroWithoutPublishingResult() {
        scenario.set(SimulationScenario.TIMEOUT_BEFORE_DISPENSE);
        DispenseCommand cmd = buildCmd("cmd-before", "101", "0.12");
        ProcessedCommand result = service.processCommand(cmd);
        assertEquals(CommandStatus.DONE, result.status());
        assertEquals("FAILED", result.result());
        assertEquals(0, BigDecimal.ZERO.compareTo(result.volumeDispensedMl()));
        assertEquals(1, publishedEvents.size());
        assertTrue(publishedEvents.get(0).contains("DISPENSE_ACK"));
        assertEquals(result, commandRepository.findByCommandId(cmd.commandId()).orElseThrow());
        service.processCommand(cmd);
        assertEquals(0, new BigDecimal("50.00").compareTo(slotRepository.findByMachineIdAndSlotId("1", "101").orElseThrow().getRemainingMl()));
    }

    @Test
    void timeoutAfterDispensePersistsSuccessAndDeductsOnlyOnce() {
        scenario.set(SimulationScenario.TIMEOUT_AFTER_DISPENSE);
        DispenseCommand cmd = buildCmd("cmd-after", "101", "0.12");
        ProcessedCommand result = service.processCommand(cmd);
        assertEquals(CommandStatus.DONE, result.status());
        assertEquals("SUCCESS", result.result());
        assertEquals(0, new BigDecimal("0.12").compareTo(result.volumeDispensedMl()));
        assertEquals(1, publishedEvents.size());
        assertTrue(publishedEvents.get(0).contains("DISPENSE_ACK"));
        assertEquals(result, commandRepository.findByCommandId(cmd.commandId()).orElseThrow());
        service.processCommand(cmd);
        assertEquals(0, new BigDecimal("49.88").compareTo(slotRepository.findByMachineIdAndSlotId("1", "101").orElseThrow().getRemainingMl()));
    }

    @Test
    void offlineScenarioShouldStopHeartbeatAndIgnoreCommands() {
        scenario.set(SimulationScenario.OFFLINE);
        HeartbeatService hb = new HeartbeatService(config, new SimulatorMqttPublisher() {
            @Override public void publishStatus(String jsonPayload) { publishedStatus.add(jsonPayload); }
            @Override public void publishEvent(String jsonPayload) { publishedEvents.add(jsonPayload); }
            @Override public boolean isConnected() { return true; }
        }, scenario::get, msg -> {});

        assertFalse(hb.publishHeartbeatOnce());
        assertTrue(publishedStatus.isEmpty());
        assertNull(service.processCommand(buildCmd("cmd-offline-1", "101", "2.00")));
    }

    @Test
    void duplicateCommandIdWithDifferentPayloadShouldBeRejected() {
        service.processCommand(buildCmd("cmd-conflict-1", "101", "2.00"));
        DispenseCommand modifiedPayload = buildCmd("cmd-conflict-1", "101", "9.00");

        service.processCommand(modifiedPayload);
        assertTrue(publishedEvents.get(publishedEvents.size() - 1).contains("PAYLOAD_CONFLICT"));

        SlotState slot = slotRepository.findByMachineIdAndSlotId("1", "101").orElseThrow();
        assertEquals(0, new BigDecimal("48.00").compareTo(slot.getRemainingMl()));
    }

    @Test
    void shouldPublishBackendCompatibleAckAndResult()
            throws Exception {

        DispenseCommand command = buildCmd("cmd-contract-001", "101", "0.12");

        ProcessedCommand result = service.processCommand(command);

        assertNotNull(result);
        assertEquals(CommandStatus.DONE, result.status());
        assertEquals("SUCCESS", result.result());

        assertEquals(2, publishedEvents.size());

        ObjectMapper mapper = new ObjectMapper();

        JsonNode ack = mapper.readTree(publishedEvents.get(0));
        JsonNode response = mapper.readTree(publishedEvents.get(1));

        // ACK contract
        assertEquals("DISPENSE_ACK", ack.path("type").asText());

        assertTrue(ack.path("machineId").isIntegralNumber());
        assertEquals(1L, ack.path("machineId").asLong());

        assertEquals(
                config.getDeviceIdentity(),
                ack.path("deviceIdentity").asText());

        assertEquals(
                command.commandId(),
                ack.path("commandId").asText());

        assertEquals("ACCEPTED", ack.path("status").asText());

        assertFalse(ack.path("eventId").asText().isBlank());

        assertDoesNotThrow(() -> Instant.parse(ack.path("timestamp").asText()));

        // RESULT contract
        assertEquals(
                "DISPENSE_RESULT",
                response.path("type").asText());

        assertTrue(response.path("machineId").isIntegralNumber());
        assertEquals(1L, response.path("machineId").asLong());

        assertEquals(
                config.getDeviceIdentity(),
                response.path("deviceIdentity").asText());

        assertEquals(
                command.commandId(),
                response.path("commandId").asText());

        assertEquals("101", response.path("slotId").asText());
        assertEquals("SUCCESS", response.path("status").asText());

        assertTrue(response.path("volumeDispensedMl").isNumber());

        assertEquals(
                0,
                new BigDecimal("0.12").compareTo(
                        response.path("volumeDispensedMl").decimalValue()));

        assertFalse(response.has("errorCode"));

        assertFalse(response.path("eventId").asText().isBlank());

        assertNotEquals(
                ack.path("eventId").asText(),
                response.path("eventId").asText());

        assertDoesNotThrow(() -> Instant.parse(response.path("timestamp").asText()));
    }

    @Test
    void shouldReplayCachedResultAfterRestartWithoutDispensingAgain() {

        DispenseCommand command = buildCmd("cmd-restart-001", "101", "0.12");

        // First execution
        ProcessedCommand first = service.processCommand(command);

        assertEquals(CommandStatus.DONE, first.status());
        assertEquals("SUCCESS", first.result());

        SlotState slotAfterFirst = slotRepository
                .findByMachineIdAndSlotId("1", "101")
                .orElseThrow();

        assertEquals(
                0,
                new BigDecimal("49.88")
                        .compareTo(slotAfterFirst.getRemainingMl()));

        // Reopen the same SQLite database
        SqliteDatabaseManager restartedDb = new SqliteDatabaseManager(
                tempDir.resolve("service-test.db"));

        SlotStateRepository restartedSlotRepository = new SlotStateRepository(restartedDb);

        ProcessedCommandRepository restartedCommandRepository = new ProcessedCommandRepository(
                restartedDb,
                restartedSlotRepository);

        List<String> replayedEvents = new ArrayList<>();
        List<PumpState> pumpStates = new ArrayList<>();
        List<ProcessedCommand> completedResults = new ArrayList<>();

        SimulatorMqttPublisher restartedPublisher = new SimulatorMqttPublisher() {

            @Override
            public void publishStatus(String jsonPayload) {
            }

            @Override
            public void publishEvent(String jsonPayload) {
                replayedEvents.add(jsonPayload);
            }

            @Override
            public boolean isConnected() {
                return true;
            }
        };

        DispenseCommandService.Listener listener = new DispenseCommandService.Listener() {

            @Override
            public void onPumpStateChanged(
                    PumpState state,
                    String activeSlotId,
                    long durationMs) {
                pumpStates.add(state);
            }

            @Override
            public void onCommandCompleted(
                    ProcessedCommand record) {
                completedResults.add(record);
            }
        };

        DispenseCommandService restartedService = new DispenseCommandService(
                config,
                restartedPublisher,
                restartedSlotRepository,
                restartedCommandRepository,
                () -> SimulationScenario.NORMAL,
                msg -> {
                },
                listener);

        // Replay the same command after restart
        ProcessedCommand replayed = restartedService.processCommand(command);

        assertNotNull(replayed);
        assertEquals(CommandStatus.DONE, replayed.status());
        assertEquals("SUCCESS", replayed.result());

        // ACK and cached RESULT are published again
        assertEquals(2, replayedEvents.size());

        assertTrue(
                replayedEvents.get(0).contains("DISPENSE_ACK"));

        assertTrue(
                replayedEvents.get(1).contains("SUCCESS"));

        // No second pump execution
        assertTrue(pumpStates.isEmpty());

        // UI receives the cached command result
        assertEquals(1, completedResults.size());
        assertEquals(
                command.commandId(),
                completedResults.get(0).commandId());

        assertEquals(
                "SUCCESS",
                completedResults.get(0).result());

        // Inventory must remain unchanged
        SlotState slotAfterReplay = restartedSlotRepository
                .findByMachineIdAndSlotId("1", "101")
                .orElseThrow();

        assertEquals(
                0,
                new BigDecimal("49.88")
                        .compareTo(slotAfterReplay.getRemainingMl()));
    }

}
