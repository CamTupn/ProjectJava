package com.scentstation.contract;


import java.time.Instant;

public record DeviceAck(String commandId, long machineId, String deviceIdentity, Instant timestamp) {}
