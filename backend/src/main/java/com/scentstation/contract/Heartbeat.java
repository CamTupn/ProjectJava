package com.scentstation.contract;


import java.time.Instant;

public record Heartbeat(long machineId, String deviceIdentity, Instant timestamp) { }
