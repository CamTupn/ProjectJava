package com.scentstation.mqtt;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.scentstation.contract.DeviceCommand;
import com.scentstation.contract.MqttPort;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "scentstation.mqtt", name = "enabled", havingValue = "true")
public class MqttGateway implements MqttPort {
    private static final Logger log = LoggerFactory.getLogger(MqttGateway.class);
    private final MqttClient client;
    private final ObjectMapper objectMapper;

    public MqttGateway(MqttClient client, MqttProperties properties, ObjectMapper objectMapper) {
        this.client = client;
        this.objectMapper = objectMapper;
    }

    @Override public void publish(DeviceCommand command) {
        if (command == null || command.machineId() <= 0 || blank(command.commandId())) {
            throw new IllegalArgumentException("command, machineId and commandId are required");
        }
        if (command.slotId() <= 0 || blank(command.deviceIdentity()) || command.volumeMl() == null || command.volumeMl().signum() <= 0 || command.timestamp() == null) {
            throw new IllegalArgumentException("Invalid command fields");
        }
        String topic = "scentstation" + "/" + command.machineId() + "/command";
        try {
            var json = objectMapper.createObjectNode();
            json.put("type", "DISPENSE_COMMAND");
            json.put("commandId", command.commandId());
            json.put("machineId", command.machineId());
            json.put("deviceIdentity", command.deviceIdentity());
            json.put("slotId", command.slotId());
            json.put("volumeMl", command.volumeMl());
            json.put("timestamp", command.timestamp().toString());
            byte[] payload = objectMapper.writeValueAsBytes(json);
            MqttMessage message = new MqttMessage(payload);
            message.setQos(1);
            message.setRetained(false);
            client.publish(topic, message);
            log.debug("Published MQTT command {} to {}", command.commandId(), topic);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Cannot serialize MQTT command", e);
        } catch (MqttException e) {
            throw new IllegalStateException("Cannot publish MQTT command to " + topic, e);
        }
    }
    private boolean blank(String value) { return value == null || value.isBlank(); }
}
