package com.scentstation.simulator.model;

public enum SimulationScenario {
    NORMAL("Normal Operation"),
    DEVICE_ERROR("Device / Pump Error"),
    TIMEOUT_BEFORE_DISPENSE("No spray; local result only"),
    TIMEOUT_AFTER_DISPENSE("Sprayed; local result only"),
    OFFLINE("Device Offline (Stop Heartbeat)");

    private final String displayName;
    SimulationScenario(String displayName) { this.displayName = displayName; }
    public String getDisplayName() { return displayName; }
}
