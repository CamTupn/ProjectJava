package com.scentstation.simulator.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.scentstation.simulator.config.SimulatorConfig;
import com.scentstation.simulator.model.SimulationScenario;
import com.scentstation.simulator.model.SlotState;
import com.scentstation.simulator.mqtt.SimulatorMqttPublisher;
import com.scentstation.simulator.persistence.SlotStateRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class TelemetryService {

    private final SimulatorConfig config;
    private final SimulatorMqttPublisher publisher;
    private final SlotStateRepository slotRepository;
    private final Supplier<SimulationScenario> scenarioSupplier;
    private final Consumer<String> logger;
    private final ObjectMapper objectMapper;

    private ScheduledFuture<?> scheduledTask;

    public TelemetryService(
            SimulatorConfig config,
            SimulatorMqttPublisher publisher,
            SlotStateRepository slotRepository,
            Supplier<SimulationScenario> scenarioSupplier,
            Consumer<String> logger
    ) {
        this.config = config;
        this.publisher = publisher;
        this.slotRepository = slotRepository;
        this.scenarioSupplier = scenarioSupplier;
        this.logger = logger != null ? logger : msg -> {};

        this.objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(
                        SerializationFeature.WRITE_DATES_AS_TIMESTAMPS
                );
    }

    public synchronized void start(
            ScheduledExecutorService scheduler
    ) {
        stop();

        int interval = Math.max(
                1,
                config.getTelemetryIntervalSeconds()
        );

        scheduledTask = scheduler.scheduleWithFixedDelay(
                this::publishTelemetryOnce,
                2,
                interval,
                TimeUnit.SECONDS
        );
    }

    public synchronized void stop() {
        if (scheduledTask != null) {
            scheduledTask.cancel(false);
            scheduledTask = null;
        }
    }

    public boolean publishTelemetryOnce() {

        SimulationScenario scenario =
                scenarioSupplier.get();

        if (scenario == SimulationScenario.OFFLINE) {
            return false;
        }

        if (!publisher.isConnected()) {
            return false;
        }

        try {

            long machineId = parsePositiveId(
                    config.getMachineId(),
                    "machineId"
            );

            List<SlotState> slots =
                    slotRepository.findByMachineId(
                            config.getMachineId()
                    );

            boolean success = true;

            // Publish machine temperature.
            publishReading(
                    machineId,
                    null,
                    "TEMPERATURE",
                    new BigDecimal("24.5"),
                    "C"
            );

            // Publish liquid level for each slot.
            for (SlotState slot : slots) {

                try {

                    long slotId = parsePositiveId(
                            slot.getSlotId(),
                            "slotId"
                    );

                    if (slot.getRemainingMl() == null) {
                        throw new IllegalArgumentException(
                                "Slot volume must not be null"
                        );
                    }

                    publishReading(
                            machineId,
                            slotId,
                            "LIQUID_LEVEL",
                            slot.getRemainingMl(),
                            "ml"
                    );

                } catch (Exception e) {

                    success = false;

                    logger.accept(
                            "[TELEMETRY] Slot "
                                    + slot.getSlotId()
                                    + " failed: "
                                    + e.getMessage()
                    );
                }
            }

            return success;

        } catch (Exception e) {

            logger.accept(
                    "[TELEMETRY] Publish failed: "
                            + e.getMessage()
            );

            return false;
        }
    }

    private void publishReading(
            long machineId,
            Long slotId,
            String sensorType,
            BigDecimal sensorValue,
            String unit
    ) throws Exception {

        Map<String, Object> payload =
                new LinkedHashMap<>();

        payload.put("type", "TELEMETRY");
        payload.put("machineId", machineId);
        payload.put(
                "deviceIdentity",
                config.getDeviceIdentity()
        );

        if (slotId != null) {
            payload.put("slotId", slotId);
        }

        payload.put("sensorType", sensorType);
        payload.put("sensorValue", sensorValue);
        payload.put("unit", unit);
        payload.put(
                "timestamp",
                Instant.now().toString()
        );

        String json =
                objectMapper.writeValueAsString(payload);

        publisher.publishStatus(json);
    }

    private long parsePositiveId(
            String value,
            String field
    ) {

        try {

            long id = Long.parseLong(value);

            if (id <= 0) {
                throw new NumberFormatException();
            }

            return id;

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    field + " must be a positive numeric ID: "
                            + value,
                    e
            );
        }
    }
}
