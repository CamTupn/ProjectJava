package com.scentstation.mqtt;
import com.scentstation.contract.*;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
@Component
@ConditionalOnProperty(prefix="scentstation.mqtt", name="enabled", havingValue="false", matchIfMissing=true)
public class DisabledMqttGateway implements MqttPort {
    public void publish(DeviceCommand command) { throw new IllegalStateException("MQTT is disabled"); }
}
