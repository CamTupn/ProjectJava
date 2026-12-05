package com.scentstation.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scentstation.contract.DeviceCommand;
import com.scentstation.mqtt.MqttGateway;
import com.scentstation.mqtt.MqttProperties;

import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(
        named = "MQTT_INTEGRATION_TEST",
        matches = "true"
)
class MqttGatewayIntegrationTest {

    @Test
    void publishesCommandThroughRealBroker() throws Exception {

        String brokerUrl = System.getenv()
                .getOrDefault(
                        "MQTT_BROKER_URL",
                        "tcp://127.0.0.1:1883"
                );

        String backendPassword =
                System.getenv("MQTT_PASSWORD");

        String devicePassword =
                System.getenv("MQTT_DEVICE_PASSWORD");

        assertNotNull(
                backendPassword,
                "MQTT_PASSWORD is required"
        );

        assertNotNull(
                devicePassword,
                "MQTT_DEVICE_PASSWORD is required"
        );

        ObjectMapper mapper =
                new ObjectMapper().findAndRegisterModules();

        String topic = "scentstation/1/command";

        BlockingQueue<MqttMessage> receivedMessages =
                new ArrayBlockingQueue<>(10);

        MqttClient backendClient = new MqttClient(
                brokerUrl,
                "gateway-test-" + UUID.randomUUID(),
                new MemoryPersistence()
        );

        MqttClient deviceClient = new MqttClient(
                brokerUrl,
                "device-test-" + UUID.randomUUID(),
                new MemoryPersistence()
        );

        try {

            deviceClient.connect(
                    options("1", devicePassword)
            );

            deviceClient.subscribe(
                    topic,
                    1,
                    (receivedTopic, message) ->
                            receivedMessages.offer(message)
            );

            backendClient.connect(
                    options(
                            "scentstation-backend",
                            backendPassword
                    )
            );

            MqttGateway gateway = new MqttGateway(
                    backendClient,
                    new MqttProperties(),
                    mapper
            );

            String commandId =
                    "integration-test-" + UUID.randomUUID();

            Instant timestamp = Instant.now();

            DeviceCommand command = new DeviceCommand(
                    commandId,
                    1L,
                    "scent-device-0001",
                    1L,
                    new BigDecimal("0.5"),
                    timestamp
            );

            gateway.publish(command);

            MqttMessage received =
                    receivedMessages.poll(
                            10,
                            TimeUnit.SECONDS
                    );

            assertNotNull(
                    received,
                    "Device did not receive MQTT command"
            );

            var json = mapper.readTree(
                    received.getPayload()
            );

            assertEquals(
                    "DISPENSE_COMMAND",
                    json.get("type").asText()
            );

            assertEquals(
                    commandId,
                    json.get("commandId").asText()
            );

            assertEquals(
                    1L,
                    json.get("machineId").asLong()
            );

            assertEquals(
                    "scent-device-0001",
                    json.get("deviceIdentity").asText()
            );

            assertEquals(
                    1L,
                    json.get("slotId").asLong()
            );

            assertEquals(
                    0,
                    new BigDecimal("0.5").compareTo(
                            json.get("volumeMl").decimalValue()
                    )
            );

            assertEquals(
                    timestamp,
                    Instant.parse(
                            json.get("timestamp").asText()
                    )
            );

            assertEquals(1, received.getQos());

            assertFalse(received.isRetained());

            System.out.println(
                    "REAL MQTT INTEGRATION TEST PASSED"
            );

            System.out.println(
                    "Topic: " + topic
            );

            System.out.println(
                    "Received payload: " + json
            );

        } finally {

            try {
                if (backendClient.isConnected()) {
                    backendClient.disconnect();
                }
            } finally {
                try {
                    backendClient.close();
                } finally {
                    try {
                        if (deviceClient.isConnected()) {
                            deviceClient.disconnect();
                        }
                    } finally {
                        deviceClient.close();
                    }
                }
            }
        }
    }

    private MqttConnectOptions options(
            String username,
            String password
    ) {

        MqttConnectOptions options =
                new MqttConnectOptions();

        options.setUserName(username);

        options.setPassword(password.toCharArray());

        options.setCleanSession(true);

        options.setAutomaticReconnect(false);

        options.setConnectionTimeout(10);

        options.setMqttVersion(
                MqttConnectOptions.MQTT_VERSION_3_1_1
        );

        return options;
    }
}
