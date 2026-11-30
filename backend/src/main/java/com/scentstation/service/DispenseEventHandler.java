package com.scentstation.service;

import com.scentstation.contract.DeviceAck;
import com.scentstation.contract.DeviceResult;
import com.scentstation.contract.DispenseNotice;
import com.scentstation.entity.DispenseExecution;
import com.scentstation.entity.DispenseExecutionStatus;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class DispenseEventHandler {

    private final DispenseService dispenseService;

    public DispenseEventHandler(
            DispenseService dispenseService
    ) {
        this.dispenseService = dispenseService;
    }

    @EventListener
    public void onDeviceAck(DeviceAck ack) {
        dispenseService.acknowledge(
                ack.commandId(),
                ack.machineId()
        );
    }

    @EventListener
    public void onDeviceResult(DeviceResult result) {

        DispenseNotice notice = new DispenseNotice(
                result.commandId(),
                result.machineId(),
                DispenseExecutionStatus.valueOf(result.status()),
                result.errorCode(),
                null,
                result.volumeDispensedMl()
        );

        dispenseService.recordNotice(notice);
    }

    public DispenseExecution handleResult(
            DispenseNotice notice
    ) {
        return dispenseService.recordNotice(notice);
    }
}