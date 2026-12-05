package com.scentstation.mqtt;

import com.scentstation.contract.DeviceCommand;
import com.scentstation.contract.DispensePublisher;
import com.scentstation.contract.MqttPort;
import com.scentstation.entity.DispenseCommand;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@ConditionalOnProperty(
        name = "scentstation.mqtt.enabled",
        havingValue = "true"
)
public class DispenseMqttPublisher implements DispensePublisher {

    private final MqttPort mqttPort;

    public DispenseMqttPublisher(MqttPort mqttPort) {
        this.mqttPort = mqttPort;
    }

    @Override
    public void publish(DispenseCommand command) {

        DeviceCommand deviceCommand = new DeviceCommand(
                command.getCommandToken(),
                command.getMachine().getId(),
                command.getMachine().getDeviceIdentity(),
                command.getSlot().getId(),
                command.getVolumeMl(),
                Instant.now()
        );

        mqttPort.publish(deviceCommand);
    }
}