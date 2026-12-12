package com.scentstation.mqtt;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Independent Paho receive lane for command events. ACK and RESULT remain ordered
 * on a single callback thread, with no in-memory handoff before MQTT acknowledgement.
 * Status telemetry on the primary connection cannot queue ahead of command events. */
@Component
@ConditionalOnProperty(prefix = "scentstation.mqtt",
        name = {"enabled", "split-event-connection"}, havingValue = "true")
public class MqttEventSubscriber implements MqttCallbackExtended {
    private static final Logger log = LoggerFactory.getLogger(MqttEventSubscriber.class);
    private final MqttClient primary;
    private final MqttConnectOptions options;
    private final MqttMessageRouter router;
    private MqttClient eventClient;

    public MqttEventSubscriber(MqttClient primary, MqttConnectOptions options,
                               MqttMessageRouter router) {
        this.primary = primary;
        this.options = options;
        this.router = router;
    }

    @PostConstruct
    public void start() {
        try {
            eventClient = new MqttClient(primary.getServerURI(), primary.getClientId() + "-events");
            eventClient.setCallback(this);
            eventClient.connect(options);
            subscribe();
        } catch (MqttException ex) {
            stop();
            throw new IllegalStateException("MQTT event connection failed", ex);
        }
    }

    private void subscribe() throws MqttException {
        eventClient.subscribe("scentstation/+/event", 1);
        log.info("MQTT event lane subscribed: scentstation/+/event");
    }

    @Override
    public void connectComplete(boolean reconnect, String serverURI) {
        // Initial subscription is synchronous in start(); repeat only on reconnect.
        if (!reconnect) return;
        try {
            subscribe();
        } catch (MqttException ex) {
            log.error("MQTT event lane resubscription failed", ex);
        }
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) {
        if (topic != null && topic.endsWith("/event") && !message.isRetained()) {
            router.route(topic, message.getPayload());
        }
    }

    @Override
    public void connectionLost(Throwable cause) {
        log.warn("MQTT event lane disconnected; automatic reconnect enabled", cause);
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken token) { }

    @PreDestroy
    public void stop() {
        MqttClient current = eventClient;
        if (current == null) return;
        try {
            if (current.isConnected()) current.disconnect();
        } catch (MqttException ex) {
            log.warn("MQTT event lane disconnect failed", ex);
        }
        try {
            current.close();
        } catch (MqttException ex) {
            log.warn("MQTT event lane close failed", ex);
        }
    }
}
