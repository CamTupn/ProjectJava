
package com.scentstation.mqtt;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.scentstation.contract.*;
import com.scentstation.repository.MachineRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Set;

@Component
public class MqttMessageRouter {

    private static final Logger log =
            LoggerFactory.getLogger(MqttMessageRouter.class);

    private static final int MAX_PAYLOAD_SIZE = 16384;
    private static final Duration MAX_CLOCK_SKEW =
            Duration.ofSeconds(60);

    private final ObjectMapper mapper;
    private final ApplicationEventPublisher events;
    private final MachineRepository machines;

    public MqttMessageRouter(
            ObjectMapper mapper,
            ApplicationEventPublisher events,
            MachineRepository machines) {

        this.mapper = mapper;
        this.events = events;
        this.machines = machines;
    }

    public void route(String topic, byte[] payload) {

        Object event;
        long machineId = -1;
        long startedNanos = System.nanoTime();
        String messageType = "unknown";
        long ageMs = 0;

        try {

            if (topic == null
                    || payload == null
                    || payload.length == 0
                    || payload.length > MAX_PAYLOAD_SIZE) {

                throw new IllegalArgumentException(
                        "Invalid envelope");
            }

            String[] parts = topic.split("/", -1);

            if (parts.length != 3
                    || !parts[0].equals("scentstation")) {

                throw new IllegalArgumentException(
                        "Invalid topic");
            }

            JsonNode json = mapper.readTree(payload);

            if (json == null || !json.isObject()) {
                throw new IllegalArgumentException(
                        "Payload must be a JSON object");
            }

            machineId = positiveId(json, "machineId");

            if (!Long.toString(machineId).equals(parts[1])) {
                throw new IllegalArgumentException(
                        "Machine mismatch");
            }

            String identity = text(json, "deviceIdentity");

            boolean validDevice = machines.findById(machineId)
                    .map(machine ->
                            identity.equals(
                                    machine.getDeviceIdentity()))
                    .orElse(false);

            if (!validDevice) {
                throw new IllegalArgumentException(
                        "Unknown device");
            }

            Instant timestamp = Instant.parse(
                    text(json, "timestamp"));

            String type = text(json, "type");
            messageType = type;
            Duration age = Duration.between(timestamp, Instant.now());
            if (age.abs().compareTo(MAX_CLOCK_SKEW) > 0) {
                log.warn("Discarding invalid MQTT message: machineId={}, reason=Stale timestamp, type={}, timestamp={}, ageSeconds={}",
                        machineId, type, timestamp, age.getSeconds());
                return;
            }
            ageMs = age.toMillis();

            event = switch (parts[2] + ":" + type) {

                case "status:HEARTBEAT" ->
                        new Heartbeat(
                                machineId,
                                identity,
                                timestamp
                        );

                case "status:TELEMETRY" ->
                        new Telemetry(
                                machineId,
                                identity,
                                json.hasNonNull("slotId")
                                        ? positiveId(json, "slotId")
                                        : null,
                                text(json, "sensorType"),
                                number(json, "sensorValue"),
                                text(json, "unit"),
                                timestamp
                        );

                case "event:DISPENSE_ACK" ->
                        new DeviceAck(
                                text(json, "commandId"),
                                machineId,
                                identity,
                                timestamp
                        );

                case "event:DISPENSE_RESULT" ->
                        result(
                                json,
                                machineId,
                                identity,
                                timestamp
                        );

                case "event:DEVICE_FAULT" ->
                    new DeviceFault(
                        machineId,
                        identity,
                        text(json, "eventCode"),
                        text(json, "message"),
                        choice(
                                json,
                                "severity",
                                Set.of(
                                        "INFO",
                                        "WARNING",
                                        "ERROR",
                                        "CRITICAL"
                                )
                        ),
                        timestamp
                );

                default ->
                        throw new IllegalArgumentException(
                                "Unsupported message type/topic");
            };

        } catch (DateTimeParseException ex) {

            log.warn(
                    "Discarding invalid MQTT message: "
                            + "machineId={}, reason=Invalid timestamp",
                    machineId
            );
            return;

        } catch (JsonProcessingException ex) {

            log.warn(
                    "Discarding invalid MQTT message: "
                            + "machineId={}, reason=Invalid JSON",
                    machineId
            );
            return;

        } catch (IllegalArgumentException ex) {

            log.warn(
                    "Discarding invalid MQTT message: "
                            + "machineId={}, reason={}",
                    machineId,
                    ex.getMessage()
            );
            return;

        } catch (DataAccessException ex) {

            log.error(
                    "MQTT device lookup failed: "
                            + "machineId={}, error={}",
                    machineId,
                    ex.getClass().getSimpleName()
            );
            return;

        } catch (IOException ex) {

            log.warn(
                    "Unable to read MQTT payload: machineId={}",
                    machineId
            );
            return;

        } catch (RuntimeException ex) {

            log.error(
                    "MQTT routing failed: machineId={}, error={}",
                    machineId,
                    ex.getClass().getSimpleName()
            );
            return;
        }

        String eventType = event.getClass().getSimpleName();

        try {

            events.publishEvent(event);

            long processingMs = (System.nanoTime() - startedNanos) / 1_000_000L;
            if (event instanceof DeviceAck || event instanceof DeviceResult) {
                log.info("MQTT command event processed: type={}, machineId={}, ageMs={}, processingMs={}",
                        messageType, machineId, ageMs, processingMs);
            } else if (processingMs >= 2000) {
                log.warn("Slow MQTT status processing: type={}, machineId={}, ageMs={}, processingMs={}",
                        messageType, machineId, ageMs, processingMs);
            } else {
                log.debug("MQTT event published: type={}, machineId={}", eventType, machineId);
            }

        } catch (RuntimeException ex) {

            log.error(
                    "MQTT event consumer failed: "
                            + "type={}, machineId={}, error={}",
                    eventType,
                    machineId,
                    ex.getClass().getSimpleName(),
                    ex
            );
        }
    }

    private DeviceResult result(
            JsonNode json,
            long machineId,
            String identity,
            Instant timestamp) {

        String status = choice(
                json,
                "status",
                Set.of("SUCCESS", "FAILED", "UNCERTAIN")
        );

        BigDecimal volume =
                number(json, "volumeDispensedMl");

        if (volume.signum() < 0
                || (status.equals("SUCCESS")
                    && volume.signum() == 0)
                || (status.equals("FAILED")
                    && volume.signum() != 0)) {

            throw new IllegalArgumentException(
                    "Invalid result volume");
        }

        return new DeviceResult(
                text(json, "commandId"),
                machineId,
                identity,
                status,
                volume,
                json.hasNonNull("errorCode")
                        ? text(json, "errorCode")
                        : null,
                timestamp
        );
    }

    private static String text(JsonNode json, String key) {

        JsonNode value = json.get(key);

        if (value == null
                || !value.isTextual()
                || value.asText().isBlank()
                || value.asText().length() > 512) {

            throw new IllegalArgumentException(
                    "Invalid field: " + key);
        }

        return value.asText();
    }

    private static long positiveId(
            JsonNode json,
            String key) {

        JsonNode value = json.get(key);

        if (value == null
                || !value.isIntegralNumber()
                || !value.canConvertToLong()
                || value.longValue() <= 0) {

            throw new IllegalArgumentException(
                    "Invalid positive ID: " + key);
        }

        return value.longValue();
    }

    private static BigDecimal number(
            JsonNode json,
            String key) {

        JsonNode value = json.get(key);

        if (value == null || !value.isNumber()) {

            throw new IllegalArgumentException(
                    "Invalid numeric field: " + key);
        }

        return value.decimalValue();
    }

    private static String choice(
            JsonNode json,
            String key,
            Set<String> allowed) {

        String value = text(json, key);

        if (!allowed.contains(value)) {

            throw new IllegalArgumentException(
                    "Invalid value for field: " + key);
        }

        return value;
    }
}
