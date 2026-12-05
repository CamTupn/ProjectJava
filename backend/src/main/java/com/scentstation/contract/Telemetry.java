package com.scentstation.contract;

import java.math.BigDecimal;
import java.time.Instant;

public record Telemetry(long machineId, String deviceIdentity, Long slotId, String sensorType, BigDecimal sensorValue, String unit, Instant timestamp) { }
