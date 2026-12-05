package com.scentstation.contract;


import java.time.Instant;

public record DeviceFault(long machineId, String deviceIdentity, String eventCode,
                          String message, String severity, Instant timestamp) { }
