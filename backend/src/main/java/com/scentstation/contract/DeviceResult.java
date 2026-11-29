package com.scentstation.contract;

import java.math.BigDecimal;

import java.time.Instant;

public record DeviceResult(String commandId, long machineId, String deviceIdentity, String status, BigDecimal volumeDispensedMl, String errorCode, Instant timestamp) { }
