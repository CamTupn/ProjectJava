package com.scentstation.simulator.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.io.InputStream;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class SimulatorConfigTest {

    @TempDir
    Path tempDir;

    private SimulatorConfig createConfig() {
        SimulatorConfig config = new SimulatorConfig();

        config.setDataDirectory(tempDir.toString());
        config.setBrokerUrl("tcp://localhost:1883");
        config.setMachineId("1");
        config.setDeviceIdentity("scent-device-0001");
        config.setMqttUsername("1");
        config.setMqttPassword("test-password");

        return config;
    }

    @Test
    void shouldSaveLocalSettings() throws Exception {
        SimulatorConfig config = createConfig();

        config.saveLocalSettings();

        Path settingsPath =
                tempDir.resolve("simulator-settings.properties");

        assertTrue(Files.exists(settingsPath));

        Properties props = new Properties();

        try (InputStream in = Files.newInputStream(settingsPath)) {
            props.load(in);
        }

        assertEquals(
                "tcp://localhost:1883",
                props.getProperty("mqtt.broker-url")
        );

        assertEquals(
                "1",
                props.getProperty("simulator.machine-id")
        );

        assertEquals(
                "scent-device-0001",
                props.getProperty("simulator.device-identity")
        );

        assertEquals(
                "1",
                props.getProperty("mqtt.username")
        );
    }

    @Test
    void shouldRestoreLocalSettings() throws Exception {
        SimulatorConfig original = createConfig();

        original.saveLocalSettings();

        SimulatorConfig restored = new SimulatorConfig();
        restored.setDataDirectory(tempDir.toString());

        restored.loadLocalSettings();

        assertEquals(
                original.getBrokerUrl(),
                restored.getBrokerUrl()
        );

        assertEquals(
                original.getMachineId(),
                restored.getMachineId()
        );

        assertEquals(
                original.getDeviceIdentity(),
                restored.getDeviceIdentity()
        );

        assertEquals(
                original.getMqttUsername(),
                restored.getMqttUsername()
        );
    }

    @Test
    void shouldNeverPersistMqttPassword() throws Exception {
        SimulatorConfig config = createConfig();

        config.saveLocalSettings();

        Path settingsPath =
                tempDir.resolve("simulator-settings.properties");

        String content = Files.readString(settingsPath);

        assertFalse(content.contains("mqtt.password"));
        assertFalse(content.contains("test-password"));

        SimulatorConfig restored = new SimulatorConfig();
        restored.setDataDirectory(tempDir.toString());

        restored.loadLocalSettings();

        assertEquals("", restored.getMqttPassword());
    }

    @Test
    void shouldKeepDefaultsWhenSettingsFileDoesNotExist() {
        SimulatorConfig config = new SimulatorConfig();

        config.setDataDirectory(tempDir.toString());

        assertDoesNotThrow(config::loadLocalSettings);

        assertEquals("simulator-001", config.getMachineId());
        assertEquals("simulator-device-001", config.getDeviceIdentity());
        assertEquals("tcp://localhost:1883", config.getBrokerUrl());
        assertEquals("", config.getMqttPassword());
    }

    @Test
    void shouldResolveCorrectDatabaseAfterRestore()
            throws Exception {

        SimulatorConfig original = createConfig();
        original.saveLocalSettings();

        SimulatorConfig restored = new SimulatorConfig();
        restored.setDataDirectory(tempDir.toString());
        restored.loadLocalSettings();

        assertEquals(
                tempDir.resolve("simulator-1.db"),
                restored.resolveDatabasePath()
        );
    }
}
