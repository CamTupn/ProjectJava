package com.scentstation.contract;

import java.math.BigDecimal;
import java.time.Instant;

/** Command envelope shared by Backend and the device simulator. */
public record DeviceCommand(String commandId, long machineId, String deviceIdentity, long slotId, BigDecimal volumeMl, Instant timestamp) {}
