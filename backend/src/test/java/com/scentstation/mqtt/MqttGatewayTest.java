package com.scentstation.mqtt;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scentstation.contract.DeviceCommand;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MqttGatewayTest {
    @Test void publishesExpectedTopicJsonQosAndRetain() throws Exception {
        MqttClient client = mock(MqttClient.class);
        MqttProperties properties = new MqttProperties();
        MqttGateway gateway = new MqttGateway(client, properties, new ObjectMapper().findAndRegisterModules());
        gateway.publish(new DeviceCommand("cmd-1", 1L, "identity-1", 2L, java.math.BigDecimal.ONE, java.time.Instant.now()));
        verify(client).publish(eq("scentstation/1/command"), argThat(message -> {
            try {
                var json = new ObjectMapper().findAndRegisterModules().readTree(message.getPayload());
                return message.getQos() == 1 && !message.isRetained()
                        && "cmd-1".equals(json.get("commandId").asText())
                        && json.get("machineId").longValue() == 1L && "DISPENSE_COMMAND".equals(json.get("type").asText());
            } catch (Exception e) { return false; }
        }));
    }

    @Test void rejectsCommandWithoutMachineId() {
        MqttGateway gateway = new MqttGateway(mock(MqttClient.class), new MqttProperties(), new ObjectMapper().findAndRegisterModules());
        assertThrows(IllegalArgumentException.class,
                () -> gateway.publish(new DeviceCommand("cmd-1", 0L, "identity-1", 2L, java.math.BigDecimal.ONE, java.time.Instant.now())));
    }
}
