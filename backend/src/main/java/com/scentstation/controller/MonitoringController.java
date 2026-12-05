
package com.scentstation.controller;

import com.scentstation.common.security.CurrentUserService;
import com.scentstation.dto.response.*;
import com.scentstation.service.MonitoringService;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/monitoring")
@RequiredArgsConstructor
@PreAuthorize("""
        hasAnyRole(
            'BRAND_ADMIN',
            'OPERATIONS_MANAGER',
            'TECHNICIAN'
        )
        """)
public class MonitoringController {

    private final MonitoringService monitoringService;
    private final CurrentUserService currentUserService;

    @GetMapping("/overview")
    public ResponseEntity<MonitoringOverviewResponse> getOverview() {

        return ResponseEntity.ok(
                monitoringService.getOverview(
                        getCurrentTenantId()
                )
        );
    }

    @GetMapping("/machines/{machineId}")
    public ResponseEntity<MachineMonitoringResponse> getMachineMonitoring(
            @PathVariable Long machineId
    ) {

        return ResponseEntity.ok(
                monitoringService.getMachineMonitoring(
                        machineId,
                        getCurrentTenantId()
                )
        );
    }

    @GetMapping("/machines/{machineId}/sensor-readings")
    public ResponseEntity<Page<SensorReadingResponse>> getSensorReadings(
            @PathVariable Long machineId,
            Pageable pageable
    ) {

        return ResponseEntity.ok(
                monitoringService.getSensorReadings(
                        machineId,
                        getCurrentTenantId(),
                        pageable
                )
        );
    }

    @GetMapping("/machines/{machineId}/device-events")
    public ResponseEntity<Page<DeviceEventResponse>> getDeviceEvents(
            @PathVariable Long machineId,
            Pageable pageable
    ) {

        return ResponseEntity.ok(
                monitoringService.getDeviceEvents(
                        machineId,
                        getCurrentTenantId(),
                        pageable
                )
        );
    }

    private Long getCurrentTenantId() {

        Long tenantId =
                currentUserService.getCurrentTenantId();

        if (tenantId == null) {
            throw new AccessDeniedException(
                    "A tenant-scoped account is required"
            );
        }

        return tenantId;
    }
}
