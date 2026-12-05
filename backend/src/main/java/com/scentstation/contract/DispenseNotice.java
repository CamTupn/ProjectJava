package com.scentstation.contract;

import com.scentstation.entity.DispenseExecutionStatus;
import java.math.BigDecimal;

public record DispenseNotice(
        String commandToken,
        Long machineId,
        DispenseExecutionStatus status,
        String errorCode,
        String telemetry,
        BigDecimal volumeDispensedMl
) {
}